package com.nexusapi.gateway.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusapi.common.ApiEvent;
import com.nexusapi.common.ApiException;
import com.nexusapi.common.AuthenticatedUser;
import com.nexusapi.common.EventPublisher;
import com.nexusapi.common.RateLimiter;
import com.nexusapi.common.enums.ApiLifecycle;
import com.nexusapi.common.enums.AuthType;
import com.nexusapi.common.enums.RouteStatus;
import com.nexusapi.common.enums.Visibility;
import com.nexusapi.identity.service.ApiKeyService;
import com.nexusapi.persistence.entity.ApiKey;
import com.nexusapi.persistence.entity.ApiRoute;
import com.nexusapi.persistence.entity.ApiVersion;
import com.nexusapi.persistence.entity.Subscription;
import com.nexusapi.persistence.repository.ApiRouteRepository;
import com.nexusapi.platform.config.CurrentUser;
import com.nexusapi.platform.crypto.KeyUtil;
import com.nexusapi.platform.security.SignatureService;
import com.nexusapi.subscriptions.service.SubscriptionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class GatewayService {
    private record RouteMatch(ApiRoute route, ApiVersion version) {}
    public record ProxyResponse(int status, byte[] body, String contentType, long latencyMs,
                                UUID apiId, UUID apiVersionId, UUID organizationId, UUID subscriptionId,
                                UUID apiKeyId, String path, String method) {}

    private static final Duration WINDOW = Duration.ofMinutes(1);
    private static final Set<String> FORWARDED_HEADERS = Set.of("content-type", "accept", "x-request-id",
            "x-correlation-id", "user-agent", "x-client-version");

    private final ApiRouteRepository routes;
    private final ApiKeyService apiKeys;
    private final SubscriptionService subscriptions;
    private final RateLimiter rateLimiter;
    private final SignatureService signatureService;
    private final EventPublisher eventPublisher;
    private final CurrentUser currentUser;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final int maxBodyBytes;
    private final long signatureMaxSkewSeconds;

    public GatewayService(ApiRouteRepository routes, ApiKeyService apiKeys, SubscriptionService subscriptions,
                          RateLimiter rateLimiter, SignatureService signatureService, EventPublisher eventPublisher,
                          CurrentUser currentUser, ObjectMapper objectMapper,
                          @Value("${nexus.gateway.connect-timeout-ms:3000}") int connectTimeoutMs,
                          @Value("${nexus.gateway.read-timeout-ms:10000}") int readTimeoutMs,
                          @Value("${nexus.gateway.max-body-bytes:1048576}") int maxBodyBytes,
                          @Value("${nexus.security.signature-max-skew-seconds:300}") long signatureMaxSkewSeconds) {
        this.routes = routes;
        this.apiKeys = apiKeys;
        this.subscriptions = subscriptions;
        this.rateLimiter = rateLimiter;
        this.signatureService = signatureService;
        this.eventPublisher = eventPublisher;
        this.currentUser = currentUser;
        this.objectMapper = objectMapper;
        this.maxBodyBytes = maxBodyBytes;
        this.signatureMaxSkewSeconds = signatureMaxSkewSeconds;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Transactional(readOnly = true)
    public ProxyResponse execute(HttpServletRequest request, byte[] body) {
        long started = System.nanoTime();
        String path = request.getRequestURI().substring("/gateway".length());
        if (path.isBlank()) path = "/";
        String method = request.getMethod().toUpperCase(Locale.ROOT);
        RouteMatch match = findRoute(path, method);
        if (match == null) {
            return error(HttpStatus.NOT_FOUND, "No active route matches " + method + " " + path, path, method, started, null);
        }
        ApiRoute route = match.route();
        ApiVersion version = match.version();
        UUID organizationId = null;
        UUID subscriptionId = null;
        UUID apiKeyId = null;
        try {
            validateRequest(request, body, route);
            Subscription subscription = null;
            AuthType auth = route.getAuthType();
            if (auth == AuthType.API_KEY || auth == AuthType.HMAC || auth == AuthType.API_KEY_OR_JWT) {
                String rawKey = request.getHeader("X-API-Key");
                if (rawKey != null && !rawKey.isBlank()) {
                    ApiKey apiKey = apiKeys.validate(rawKey);
                    organizationId = apiKey.getOrganization().getId();
                    apiKeyId = apiKey.getId();
                    if (auth == AuthType.HMAC) verifySignature(request, apiKey, body);
                    subscription = requireSubscription(organizationId, version, apiKey.getOrganization().getName());
                } else if (auth == AuthType.API_KEY_OR_JWT) {
                    AuthenticatedUser user = currentUser.get().orElseThrow(() -> ApiException.unauthorized("API key or Bearer token required"));
                    organizationId = user.organizationId();
                    subscription = requireSubscription(organizationId, version, null);
                } else {
                    throw ApiException.unauthorized("X-API-Key header required");
                }
            } else if (auth == AuthType.JWT) {
                AuthenticatedUser user = currentUser.get().orElseThrow(() -> ApiException.unauthorized("Bearer token required"));
                organizationId = user.organizationId();
                subscription = requireSubscription(organizationId, version, null);
            }
            if (subscription != null) {
                subscriptionId = subscription.getId();
                subscriptions.ensureQuota(subscription);
            }
            int limit = Math.min(route.getRateLimit(),
                    subscription == null ? route.getRateLimit() : subscription.getPlan().getRateLimit());
            String rateKey = apiKeyId != null ? "key:" + apiKeyId
                    : organizationId != null ? "org:" + organizationId : "ip:" + clientIp(request);
            if (!rateLimiter.allow(rateKey + ":" + route.getId(), limit, WINDOW)) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED",
                        "Rate limit of " + limit + " requests per minute exceeded");
            }
            long remaining = rateLimiter.remaining(rateKey + ":" + route.getId(), limit, WINDOW);
            String target = chooseTarget(request, route, path, apiKeyId, organizationId);
            final UUID finalOrganizationId = organizationId;
            final UUID finalSubscriptionId = subscriptionId;
            RestClient.RequestBodySpec spec = restClient.method(HttpMethod.valueOf(method))
                    .uri(URI.create(target))
                    .headers(headers -> copyHeaders(request, headers, finalOrganizationId, finalSubscriptionId));
            if (body != null && body.length > 0) spec.body(body);
            ResponseEntity<byte[]> upstream = spec.retrieve().toEntity(byte[].class);
            long latency = (System.nanoTime() - started) / 1_000_000;
            String contentType = upstream.getHeaders().getContentType() == null
                    ? MediaType.APPLICATION_JSON_VALUE : upstream.getHeaders().getContentType().toString();
            Map<String, Object> details = details(route, target, remaining, false);
            publish(version, organizationId, subscriptionId, apiKeyId, method, path,
                    upstream.getStatusCode().value(), latency, upstream.getStatusCode().is2xxSuccessful(), null, details);
            return new ProxyResponse(upstream.getStatusCode().value(), upstream.getBody() == null ? new byte[0] : upstream.getBody(),
                    contentType, latency, version.getApi().getId(), version.getId(), organizationId, subscriptionId,
                    apiKeyId, path, method);
        } catch (ApiException e) {
            long latency = (System.nanoTime() - started) / 1_000_000;
            publish(version, organizationId, subscriptionId, apiKeyId, method, path, e.status().value(),
                    latency, false, e.getMessage(), details(route, null, 0, false));
            return errorResponse(e.status(), e.getMessage(), path, method, latency, version);
        } catch (Exception e) {
            long latency = (System.nanoTime() - started) / 1_000_000;
            publish(version, organizationId, subscriptionId, apiKeyId, method, path, HttpStatus.BAD_GATEWAY.value(),
                    latency, false, e.getMessage(), details(route, null, 0, false));
            return errorResponse(HttpStatus.BAD_GATEWAY, "Upstream request failed", path, method, latency, version);
        }
    }

    private RouteMatch findRoute(String path, String method) {
        return routes.findByStatus(RouteStatus.ACTIVE).stream()
                .filter(route -> matchesPath(path, route.getPath()))
                .filter(route -> route.getMethods().toUpperCase(Locale.ROOT).contains(method))
                .filter(route -> route.getApiVersion().getStatus() == ApiLifecycle.PUBLISHED)
                .filter(route -> route.getApiVersion().getApi().getVisibility() != Visibility.PRIVATE)
                .sorted(Comparator.comparingInt((ApiRoute r) -> r.getPath().length()).reversed())
                .map(route -> new RouteMatch(route, route.getApiVersion()))
                .findFirst().orElse(null);
    }

    private boolean matchesPath(String path, String routePath) {
        return path.equals(routePath) || path.startsWith(routePath.endsWith("/") ? routePath : routePath + "/");
    }

    private void validateRequest(HttpServletRequest request, byte[] body, ApiRoute route) {
        if (body != null && body.length > maxBodyBytes)
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "PAYLOAD_TOO_LARGE", "Request body is too large");
        Set<String> methodsWithBody = Set.of("POST", "PUT", "PATCH");
        if (methodsWithBody.contains(request.getMethod().toUpperCase(Locale.ROOT)) && body != null && body.length > 0) {
            String contentType = request.getContentType();
            if (contentType == null || !(contentType.startsWith("application/json") || contentType.startsWith("application/xml")
                    || contentType.startsWith("text/") || contentType.startsWith("application/x-www-form-urlencoded")))
                throw ApiException.badRequest("Unsupported Content-Type");
        }
        if (route.getRequiredQueryParams() != null && !route.getRequiredQueryParams().isBlank()) {
            List<String> missing = Arrays.stream(route.getRequiredQueryParams().split(","))
                    .map(String::trim).filter(s -> !s.isEmpty())
                    .filter(name -> request.getParameter(name) == null).toList();
            if (!missing.isEmpty()) throw ApiException.badRequest("Missing required query parameters: " + String.join(", ", missing));
        }
    }

    private void verifySignature(HttpServletRequest request, ApiKey key, byte[] body) {
        String signature = request.getHeader("X-Nexus-Signature");
        String timestamp = request.getHeader("X-Nexus-Timestamp");
        String secret = signatureService.deriveSigningSecret(key.getId(), key.getKeyHash());
        if (!signatureService.verify(secret, signature, timestamp, request.getMethod(), request.getRequestURI(), body, signatureMaxSkewSeconds))
            throw ApiException.unauthorized("Invalid request signature");
    }

    private Subscription requireSubscription(UUID organizationId, ApiVersion version, String orgName) {
        UUID providerOrgId = version.getApi().getProviderOrganization().getId();
        if (organizationId != null && organizationId.equals(providerOrgId)) return null;
        Subscription subscription = subscriptions.active(organizationId, version.getId());
        if (subscription == null)
            throw ApiException.forbidden("No active subscription for " + version.getApi().getName() + " " + version.getVersion());
        return subscription;
    }

    private String chooseTarget(HttpServletRequest request, ApiRoute route, String path, UUID apiKeyId, UUID organizationId) {
        String targetUrl = route.getTargetUrl();
        if (route.getCanaryWeight() > 0 && route.getCanaryUrl() != null) {
            String identity = apiKeyId != null ? apiKeyId.toString() : organizationId != null ? organizationId.toString() : clientIp(request);
            int bucket = Integer.parseInt(KeyUtil.sha256Hex(identity + path).substring(0, 2), 16) % 100;
            if (bucket < route.getCanaryWeight()) targetUrl = route.getCanaryUrl();
        }
        String base = targetUrl.endsWith("/") ? targetUrl.substring(0, targetUrl.length() - 1) : targetUrl;
        String query = request.getQueryString() == null || request.getQueryString().isBlank() ? "" : "?" + request.getQueryString();
        return base + path + query;
    }

    private void copyHeaders(HttpServletRequest request, HttpHeaders target, UUID organizationId, UUID subscriptionId) {
        Collections.list(request.getHeaderNames()).stream()
                .filter(name -> FORWARDED_HEADERS.contains(name.toLowerCase(Locale.ROOT)))
                .forEach(name -> Collections.list(request.getHeaders(name)).forEach(value -> target.add(name, value)));
        if (organizationId != null) target.add("X-Nexus-Organization", organizationId.toString());
        if (subscriptionId != null) target.add("X-Nexus-Subscription", subscriptionId.toString());
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null || forwarded.isBlank() ? request.getRemoteAddr() : forwarded.split(",")[0].trim();
    }

    private Map<String, Object> details(ApiRoute route, String target, long remaining, boolean canary) {
        Map<String, Object> details = new HashMap<>();
        details.put("routeId", route.getId().toString());
        details.put("rateLimitRemaining", remaining);
        if (target != null) details.put("target", target);
        return details;
    }

    private void publish(ApiVersion version, UUID organizationId, UUID subscriptionId, UUID apiKeyId,
                         String method, String path, int status, long latency, boolean success,
                         String error, Map<String, Object> details) {
        eventPublisher.publishApiEvent(ApiEvent.request(organizationId, version.getApi().getId(), version.getId(),
                subscriptionId, apiKeyId, method, path, status, latency, success, error, details));
    }

    private ProxyResponse error(HttpStatus status, String message, String path, String method, long started, ApiVersion version) {
        long latency = (System.nanoTime() - started) / 1_000_000;
        return errorResponse(status, message, path, method, latency, version);
    }

    private ProxyResponse errorResponse(HttpStatus status, String message, String path, String method, long latency, ApiVersion version) {
        byte[] body;
        try {
            body = objectMapper.writeValueAsBytes(Map.of("status", status.value(), "error", status.getReasonPhrase(), "message", message));
        } catch (Exception e) {
            body = message.getBytes(StandardCharsets.UTF_8);
        }
        return new ProxyResponse(status.value(), body, MediaType.APPLICATION_JSON_VALUE, latency,
                version == null ? null : version.getApi().getId(), version == null ? null : version.getId(),
                null, null, null, path, method);
    }
}
