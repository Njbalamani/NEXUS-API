package com.nexusapi.testing.service;

import com.nexusapi.catalog.dto.EndpointResponse;
import com.nexusapi.catalog.service.CatalogService;
import com.nexusapi.common.ApiException;
import com.nexusapi.common.Roles;
import com.nexusapi.common.enums.ApiLifecycle;
import com.nexusapi.common.enums.RouteStatus;
import com.nexusapi.common.enums.TestResult;
import com.nexusapi.persistence.entity.ApiRoute;
import com.nexusapi.persistence.entity.ApiVersion;
import com.nexusapi.persistence.entity.TestRun;
import com.nexusapi.persistence.repository.ApiRouteRepository;
import com.nexusapi.persistence.repository.TestRunRepository;
import com.nexusapi.platform.config.CurrentUser;
import com.nexusapi.subscriptions.service.SubscriptionService;
import com.nexusapi.testing.dto.HealthCheckResponse;
import com.nexusapi.testing.dto.TestRunRequest;
import com.nexusapi.testing.dto.TestRunResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriUtils;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class TestRunService {
    private final TestRunRepository runs;
    private final ApiRouteRepository routes;
    private final CatalogService catalog;
    private final SubscriptionService subscriptions;
    private final CurrentUser currentUser;
    private final RestClient restClient;

    public TestRunService(TestRunRepository runs, ApiRouteRepository routes, CatalogService catalog,
                          SubscriptionService subscriptions, CurrentUser currentUser,
                          @Value("${nexus.testing.connect-timeout-ms:3000}") int connectTimeoutMs,
                          @Value("${nexus.testing.read-timeout-ms:10000}") int readTimeoutMs) {
        this.runs = runs;
        this.routes = routes;
        this.catalog = catalog;
        this.subscriptions = subscriptions;
        this.currentUser = currentUser;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public TestRunResponse execute(TestRunRequest request) {
        ApiVersion version = catalog.findVersion(request.apiVersionId());
        authorize(version);
        String method = request.method() == null ? "GET" : request.method().toUpperCase(Locale.ROOT);
        String path = request.path() == null || request.path().isBlank() ? "/" : request.path();
        if (!path.startsWith("/")) throw ApiException.badRequest("path must start with /");
        String url = resolveUrl(version, request.baseUrl(), path, method);
        long started = System.nanoTime();
        int status = 0;
        String responseBody = "";
        TestResult result = TestResult.ERROR;
        String validation = null;
        try {
            ResponseEntity<String> response = send(url, method, request.headers(), request.body());
            status = response.getStatusCode().value();
            responseBody = response.getBody() == null ? "" : response.getBody();
            result = validate(request, status, responseBody);
            validation = result == TestResult.PASSED ? "Validation passed" : "Validation failed";
        } catch (RestClientResponseException e) {
            status = e.getStatusCode().value();
            responseBody = e.getResponseBodyAsString() == null ? "" : e.getResponseBodyAsString();
            result = validate(request, status, responseBody);
            validation = result == TestResult.PASSED ? "Validation passed" : "Validation failed";
        } catch (Exception e) {
            validation = e.getMessage() == null ? "Request failed" : e.getMessage();
        }
        long latency = (System.nanoTime() - started) / 1_000_000;
        TestRun run = new TestRun();
        var principal = currentUser.required();
        run.setOrganizationId(principal.organizationId());
        run.setUserId(principal.userId());
        run.setApiVersionId(version.getId());
        run.setMethod(method);
        run.setPath(path);
        run.setHeadersJson(toJson(request.headers()));
        run.setRequestBody(request.body());
        run.setExpectedStatus(request.expectedStatus());
        run.setExpectedBodyContains(request.expectedBodyContains());
        run.setActualStatus(status == 0 ? null : status);
        run.setResponseBody(truncate(responseBody));
        run.setValidationMessage(validation);
        run.setLatencyMs(latency);
        run.setResult(result);
        return toResponse(runs.save(run));
    }

    public List<TestRunResponse> history(java.util.UUID apiVersionId) {
        var principal = currentUser.required();
        return runs.findByOrganizationId(principal.organizationId()).stream()
                .filter(run -> apiVersionId == null || run.getApiVersionId().equals(apiVersionId))
                .sorted(Comparator.comparing(TestRun::getCreatedAt).reversed())
                .limit(100).map(this::toResponse).toList();
    }

    public TestRunResponse get(UUID id) {
        TestRun run = runs.findById(id).orElseThrow(() -> ApiException.notFound("Test run not found"));
        var principal = currentUser.required();
        if (!principal.hasRole(Roles.ADMIN) && !run.getOrganizationId().equals(principal.organizationId()))
            throw ApiException.forbidden("Test run belongs to another organization");
        return toResponse(run);
    }

    public List<HealthCheckResponse> health(UUID apiVersionId) {
        ApiVersion version = catalog.findVersion(apiVersionId);
        authorize(version);
        List<EndpointResponse> endpoints = catalog.endpoints(apiVersionId).stream()
                .filter(endpoint -> "GET".equals(endpoint.method())).toList();
        List<HealthCheckResponse> results = new ArrayList<>();
        for (EndpointResponse endpoint : endpoints) {
            ApiRoute route = matchRoute(version, endpoint.path(), "GET");
            if (route == null) {
                results.add(new HealthCheckResponse(apiVersionId, "GET", endpoint.path(), null, 0, false,
                        "No active route configured"));
                continue;
            }
            String base = route.getTargetUrl().endsWith("/") ? route.getTargetUrl().substring(0, route.getTargetUrl().length() - 1) : route.getTargetUrl();
            long started = System.nanoTime();
            try {
                ResponseEntity<String> response = restClient.get().uri(URI.create(base + endpoint.path())).retrieve().toEntity(String.class);
                long latency = (System.nanoTime() - started) / 1_000_000;
                results.add(new HealthCheckResponse(apiVersionId, "GET", endpoint.path(), response.getStatusCode().value(),
                        latency, response.getStatusCode().is2xxSuccessful(), "HTTP " + response.getStatusCode().value()));
            } catch (RestClientResponseException e) {
                long latency = (System.nanoTime() - started) / 1_000_000;
                results.add(new HealthCheckResponse(apiVersionId, "GET", endpoint.path(), e.getStatusCode().value(),
                        latency, false, e.getStatusText()));
            } catch (Exception e) {
                long latency = (System.nanoTime() - started) / 1_000_000;
                results.add(new HealthCheckResponse(apiVersionId, "GET", endpoint.path(), null, latency, false,
                        e.getMessage() == null ? "Unreachable" : e.getMessage()));
            }
        }
        return results;
    }

    private ResponseEntity<String> send(String url, String method, Map<String, String> headers, String body) {
        RestClient.RequestBodySpec spec = restClient.method(HttpMethod.valueOf(method)).uri(URI.create(url))
                .headers(http -> {
                    if (headers != null) headers.forEach((name, value) -> {
                        if (!name.toLowerCase(Locale.ROOT).startsWith("host")) http.set(name, value);
                    });
                });
        if (body != null && !body.isBlank()) spec.body(body);
        return spec.retrieve().toEntity(String.class);
    }

    private String resolveUrl(ApiVersion version, String baseUrl, String path, String method) {
        if (baseUrl != null && !baseUrl.isBlank()) {
            String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
            return base + "/gateway" + path;
        }
        ApiRoute route = matchRoute(version, path, method);
        if (route == null) throw ApiException.badRequest("No active route matches " + method + " " + path);
        String base = route.getTargetUrl().endsWith("/") ? route.getTargetUrl().substring(0, route.getTargetUrl().length() - 1) : route.getTargetUrl();
        return base + path;
    }

    private ApiRoute matchRoute(ApiVersion version, String path, String method) {
        return routes.findByApiVersionId(version.getId()).stream()
                .filter(route -> route.getStatus() == RouteStatus.ACTIVE)
                .filter(route -> route.getMethods().toUpperCase(Locale.ROOT).contains(method))
                .filter(route -> path.equals(route.getPath()) || path.startsWith(route.getPath().endsWith("/") ? route.getPath() : route.getPath() + "/"))
                .sorted(Comparator.comparingInt((ApiRoute r) -> r.getPath().length()).reversed())
                .findFirst().orElse(null);
    }

    private void authorize(ApiVersion version) {
        var principal = currentUser.required();
        if (principal.hasRole(Roles.ADMIN) || principal.organizationId().equals(version.getApi().getProviderOrganization().getId())) return;
        if (version.getStatus() == ApiLifecycle.PUBLISHED && subscriptions.active(principal.organizationId(), version.getId()) != null) return;
        throw ApiException.forbidden("No access to this API version");
    }

    private TestResult validate(TestRunRequest request, int status, String body) {
        boolean ok = true;
        if (request.expectedStatus() != null && request.expectedStatus() != status) ok = false;
        if (request.expectedBodyContains() != null && !request.expectedBodyContains().isBlank()
                && (body == null || !body.contains(request.expectedBodyContains()))) ok = false;
        return ok ? TestResult.PASSED : TestResult.FAILED;
    }

    private String toJson(Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) return "{}";
        return headers.entrySet().stream().map(e -> "\"" + e.getKey().replace("\"", "\\\"") + "\":\""
                        + String.valueOf(e.getValue()).replace("\"", "\\\"") + "\"")
                .collect(Collectors.joining(",", "{", "}"));
    }

    private String truncate(String body) {
        return body == null ? "" : body.substring(0, Math.min(body.length(), 20000));
    }

    private TestRunResponse toResponse(TestRun run) {
        return new TestRunResponse(run.getId(), run.getApiVersionId(), run.getMethod(), run.getPath(),
                run.getExpectedStatus(), run.getActualStatus(), run.getResponseBody(), run.getLatencyMs(),
                run.getResult().name(), run.getValidationMessage(), run.getCreatedAt());
    }
}
