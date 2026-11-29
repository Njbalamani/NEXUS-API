package com.nexusapi.catalog.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusapi.catalog.dto.*;
import com.nexusapi.common.ApiException;
import com.nexusapi.common.PageResponse;
import com.nexusapi.common.Roles;
import com.nexusapi.common.enums.*;
import com.nexusapi.persistence.entity.*;
import com.nexusapi.persistence.repository.*;
import com.nexusapi.platform.audit.AuditService;
import com.nexusapi.platform.cache.PlatformCache;
import com.nexusapi.platform.config.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class CatalogService {
    private final ApiRepository apis;
    private final ApiVersionRepository versions;
    private final ApiPlanRepository plans;
    private final ApiRouteRepository routes;
    private final OrganizationRepository organizations;
    private final OpenApiSpecService specService;
    private final PlatformCache cache;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    public CatalogService(ApiRepository apis, ApiVersionRepository versions, ApiPlanRepository plans,
                          ApiRouteRepository routes, OrganizationRepository organizations,
                          OpenApiSpecService specService, PlatformCache cache, ObjectMapper objectMapper,
                          AuditService auditService, CurrentUser currentUser) {
        this.apis = apis;
        this.versions = versions;
        this.plans = plans;
        this.routes = routes;
        this.organizations = organizations;
        this.specService = specService;
        this.cache = cache;
        this.objectMapper = objectMapper;
        this.auditService = auditService;
        this.currentUser = currentUser;
    }

    public ApiResponse createApi(ApiRequest request) {
        var principal = currentUser.required();
        if (!(principal.hasRole(Roles.ADMIN) || principal.hasRole(Roles.OWNER) || principal.hasRole(Roles.DEVELOPER)))
            throw ApiException.forbidden("Only developers may publish APIs");
        Organization org = organizations.findById(principal.organizationId())
                .orElseThrow(() -> ApiException.notFound("Organization not found"));
        ApiDefinition api = new ApiDefinition();
        api.setProviderOrganization(org);
        api.setName(request.name());
        api.setSlug(uniqueSlug(request.slug() == null ? request.name() : request.slug()));
        api.setDescription(request.description());
        api.setCategory(request.category());
        api.setDocumentation(request.documentation());
        api.setVisibility(request.visibility() == null ? Visibility.PUBLIC : request.visibility());
        api.setStatus(ApiLifecycle.DRAFT);
        ApiDefinition saved = apis.save(api);
        cache.evictPrefix("discover");
        auditService.log("API_CREATED", "API", saved.getId().toString(), saved.getName());
        return toResponse(saved);
    }

    public List<ApiResponse> listMine() {
        var principal = currentUser.required();
        List<ApiDefinition> list = principal.hasRole(Roles.ADMIN) ? apis.findAll() : apis.findByProviderOrganizationId(principal.organizationId());
        return list.stream().map(this::toResponse).toList();
    }

    public PageResponse<ApiResponse> discover(String query, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        String key = "discover:" + (query == null ? "" : query) + ":" + safePage + ":" + safeSize;
        Optional<String> cached = cache.get(key, String.class);
        if (cached.isPresent()) {
            try {
                return objectMapper.readValue(cached.get(), new TypeReference<>() {});
            } catch (Exception ignored) {
                cache.evict(key);
            }
        }
        Page<ApiDefinition> found = apis.discover(Visibility.PUBLIC, ApiLifecycle.PUBLISHED,
                query == null ? "" : query, PageRequest.of(safePage, safeSize));
        PageResponse<ApiResponse> result = PageResponse.of(found.getContent().stream().map(this::toResponse).toList(),
                safePage, safeSize, found.getTotalElements());
        try { cache.put(key, objectMapper.writeValueAsString(result), Duration.ofMinutes(2)); }
        catch (Exception ignored) { }
        return result;
    }

    public ApiDefinition findApi(UUID id) {
        return apis.findById(id).orElseThrow(() -> ApiException.notFound("API not found"));
    }

    public ApiResponse getApi(UUID id) {
        ApiDefinition api = findApi(id);
        requireReadAccess(api);
        return toResponse(api);
    }

    public ApiResponse getApiBySlug(String slug) {
        ApiDefinition api = apis.findBySlug(slug).orElseThrow(() -> ApiException.notFound("API not found"));
        requireReadAccess(api);
        return toResponse(api);
    }

    public ApiResponse updateApi(UUID id, ApiRequest request) {
        ApiDefinition api = findApi(id);
        requireOwner(api);
        api.setName(request.name());
        api.setDescription(request.description());
        api.setCategory(request.category());
        api.setDocumentation(request.documentation());
        if (request.visibility() != null) api.setVisibility(request.visibility());
        apis.save(api);
        cache.evictPrefix("discover");
        auditService.log("API_UPDATED", "API", id.toString(), request.name());
        return toResponse(api);
    }

    public void deleteApi(UUID id) {
        ApiDefinition api = findApi(id);
        requireOwner(api);
        List<ApiVersion> allVersions = versions.findByApiId(id);
        versions.deleteAll(allVersions);
        apis.delete(api);
        cache.evictPrefix("discover");
        auditService.log("API_DELETED", "API", id.toString(), api.getName());
    }

    public ApiVersionResponse createVersion(UUID apiId, ApiVersionRequest request) {
        ApiDefinition api = findApi(apiId);
        requireOwner(api);
        if (versions.findByApiIdAndVersion(apiId, request.version()).isPresent())
            throw ApiException.conflict("Version already exists");
        specService.parse(request.openApiSpec());
        ApiVersion version = new ApiVersion();
        version.setApi(api);
        version.setVersion(request.version());
        version.setBasePath(request.basePath() == null || request.basePath().isBlank() ? "/v1" : request.basePath());
        version.setOpenApiSpec(specService.normalize(request.openApiSpec()));
        version.setChangelog(request.changelog());
        version.setStatus(ApiLifecycle.DRAFT);
        ApiVersion saved = versions.save(version);
        auditService.log("API_VERSION_CREATED", "API_VERSION", saved.getId().toString(), saved.getVersion());
        return toResponse(saved);
    }

    public List<ApiVersionResponse> listVersions(UUID apiId) {
        ApiDefinition api = findApi(apiId);
        requireReadAccess(api);
        return versions.findByApiId(apiId).stream().map(this::toResponse).toList();
    }

    public ApiVersion findVersion(UUID versionId) {
        return versions.findById(versionId).orElseThrow(() -> ApiException.notFound("API version not found"));
    }

    public ApiVersionResponse getVersion(UUID versionId) {
        ApiVersion version = findVersion(versionId);
        if (version.getStatus() != ApiLifecycle.PUBLISHED) requireOwner(version.getApi());
        return toResponse(version);
    }

    public String getSpec(UUID versionId) {
        ApiVersion version = findVersion(versionId);
        if (version.getStatus() != ApiLifecycle.PUBLISHED) requireOwner(version.getApi());
        return version.getOpenApiSpec();
    }

    public List<EndpointResponse> endpoints(UUID versionId) {
        ApiVersion version = findVersion(versionId);
        if (version.getStatus() != ApiLifecycle.PUBLISHED) requireOwner(version.getApi());
        return specService.endpoints(version.getOpenApiSpec());
    }

    public ApiVersionResponse publishVersion(UUID versionId) {
        ApiVersion version = findVersion(versionId);
        requireOwner(version.getApi());
        specService.parse(version.getOpenApiSpec());
        version.setStatus(ApiLifecycle.PUBLISHED);
        version.setPublishedAt(Instant.now());
        versions.save(version);
        ApiDefinition api = version.getApi();
        api.setStatus(ApiLifecycle.PUBLISHED);
        apis.save(api);
        cache.evictPrefix("discover");
        auditService.log("API_VERSION_PUBLISHED", "API_VERSION", versionId.toString(), version.getVersion());
        return toResponse(version);
    }

    public ApiVersionResponse deprecateVersion(UUID versionId) {
        ApiVersion version = findVersion(versionId);
        requireOwner(version.getApi());
        version.setStatus(ApiLifecycle.DEPRECATED);
        versions.save(version);
        if (versions.findByApiId(version.getApi().getId()).stream().noneMatch(v -> v.getStatus() == ApiLifecycle.PUBLISHED)) {
            version.getApi().setStatus(ApiLifecycle.DEPRECATED);
            apis.save(version.getApi());
        }
        cache.evictPrefix("discover");
        auditService.log("API_VERSION_DEPRECATED", "API_VERSION", versionId.toString(), version.getVersion());
        return toResponse(version);
    }

    public PlanResponse createPlan(UUID versionId, PlanRequest request) {
        ApiVersion version = findVersion(versionId);
        requireOwner(version.getApi());
        if (request.rateLimit() <= 0 || request.quotaPerMonth() <= 0)
            throw ApiException.badRequest("rateLimit and quotaPerMonth must be positive");
        ApiPlan plan = new ApiPlan();
        plan.setApiVersion(version);
        plan.setName(request.name());
        plan.setDescription(request.description());
        plan.setRateLimit(request.rateLimit());
        plan.setQuotaPerMonth(request.quotaPerMonth());
        plan.setPriceCents(request.priceCents());
        plan.setInterval(request.interval() == null ? BillingInterval.MONTHLY : request.interval());
        return toResponse(plans.save(plan));
    }

    public List<PlanResponse> listPlans(UUID versionId) {
        findVersion(versionId);
        return plans.findByApiVersionId(versionId).stream().map(this::toResponse).toList();
    }

    public RouteResponse createRoute(UUID versionId, RouteRequest request) {
        ApiVersion version = findVersion(versionId);
        requireOwner(version.getApi());
        validateTarget(request.targetUrl());
        if (request.canaryUrl() != null && !request.canaryUrl().isBlank()) validateTarget(request.canaryUrl());
        if (request.canaryWeight() < 0 || request.canaryWeight() > 100)
            throw ApiException.badRequest("canaryWeight must be between 0 and 100");
        if (request.canaryWeight() > 0 && (request.canaryUrl() == null || request.canaryUrl().isBlank()))
            throw ApiException.badRequest("canaryUrl is required when canaryWeight > 0");
        ApiRoute route = new ApiRoute();
        applyRoute(route, version, request);
        ApiRoute saved = routes.save(route);
        auditService.log("API_ROUTE_CREATED", "API_ROUTE", saved.getId().toString(), saved.getPath());
        return toResponse(saved);
    }

    public List<RouteResponse> listRoutes(UUID versionId) {
        ApiVersion version = findVersion(versionId);
        requireReadAccess(version.getApi());
        return routes.findByApiVersionId(versionId).stream().map(this::toResponse).toList();
    }

    public RouteResponse updateRoute(UUID versionId, UUID routeId, RouteRequest request) {
        ApiVersion version = findVersion(versionId);
        requireOwner(version.getApi());
        ApiRoute route = routes.findById(routeId).orElseThrow(() -> ApiException.notFound("Route not found"));
        if (!route.getApiVersion().getId().equals(versionId)) throw ApiException.notFound("Route not found");
        validateTarget(request.targetUrl());
        applyRoute(route, version, request);
        routes.save(route);
        auditService.log("API_ROUTE_UPDATED", "API_ROUTE", routeId.toString(), route.getPath());
        return toResponse(route);
    }

    public void deleteRoute(UUID versionId, UUID routeId) {
        ApiVersion version = findVersion(versionId);
        requireOwner(version.getApi());
        ApiRoute route = routes.findById(routeId).orElseThrow(() -> ApiException.notFound("Route not found"));
        if (!route.getApiVersion().getId().equals(versionId)) throw ApiException.notFound("Route not found");
        routes.delete(route);
        auditService.log("API_ROUTE_DELETED", "API_ROUTE", routeId.toString(), route.getPath());
    }

    public ApiResponse toResponse(ApiDefinition api) {
        int versionCount = versions.findByApiId(api.getId()).size();
        return new ApiResponse(api.getId(), api.getName(), api.getSlug(), api.getDescription(), api.getCategory(),
                api.getVisibility().name(), api.getStatus().name(), api.getProviderOrganization().getId(),
                api.getProviderOrganization().getName(), versionCount, api.getCreatedAt());
    }

    private ApiVersionResponse toResponse(ApiVersion version) {
        int count = version.getOpenApiSpec() == null ? 0 : specService.endpoints(version.getOpenApiSpec()).size();
        return new ApiVersionResponse(version.getId(), version.getApi().getId(), version.getVersion(), version.getBasePath(),
                version.getStatus().name(), version.getChangelog(), version.getPublishedAt(), version.getCreatedAt(), count);
    }

    private PlanResponse toResponse(ApiPlan plan) {
        return new PlanResponse(plan.getId(), plan.getApiVersion().getId(), plan.getName(), plan.getDescription(),
                plan.getRateLimit(), plan.getQuotaPerMonth(), plan.getPriceCents(), plan.getInterval().name());
    }

    private RouteResponse toResponse(ApiRoute route) {
        return new RouteResponse(route.getId(), route.getApiVersion().getId(), route.getName(), route.getPath(),
                route.getMethods(), route.getTargetUrl(), route.getCanaryUrl(), route.getCanaryWeight(),
                route.getAuthType().name(), route.getRateLimit(), route.getRequiredQueryParams(), route.getStatus().name());
    }

    private void applyRoute(ApiRoute route, ApiVersion version, RouteRequest request) {
        route.setApiVersion(version);
        route.setName(request.name());
        route.setPath(request.path().startsWith("/") ? request.path() : "/" + request.path());
        route.setMethods(request.methods() == null || request.methods().isBlank()
                ? "GET,POST,PUT,PATCH,DELETE" : request.methods().toUpperCase(Locale.ROOT));
        route.setTargetUrl(request.targetUrl());
        route.setCanaryUrl(request.canaryUrl());
        route.setCanaryWeight(request.canaryWeight());
        route.setAuthType(request.authType() == null ? AuthType.API_KEY : request.authType());
        route.setRateLimit(request.rateLimit() > 0 ? request.rateLimit() : 60);
        route.setRequiredQueryParams(request.requiredQueryParams());
    }

    private void validateTarget(String url) {
        try {
            URI uri = URI.create(url);
            if (!"http".equalsIgnoreCase(uri.getScheme()) && !"https".equalsIgnoreCase(uri.getScheme()))
                throw ApiException.badRequest("targetUrl must use http or https");
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Invalid targetUrl");
        }
    }

    private String uniqueSlug(String candidate) {
        String base = candidate.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (base.isEmpty()) base = "api";
        String slug = base;
        int counter = 1;
        while (apis.findBySlug(slug).isPresent()) slug = base + "-" + counter++;
        return slug;
    }

    private void requireReadAccess(ApiDefinition api) {
        if (api.getVisibility() == Visibility.PUBLIC && api.getStatus() == ApiLifecycle.PUBLISHED) return;
        requireOwner(api);
    }

    public void requireOwner(ApiDefinition api) {
        var principal = currentUser.required();
        if (!principal.hasRole(Roles.ADMIN) && !principal.organizationId().equals(api.getProviderOrganization().getId()))
            throw ApiException.forbidden("API belongs to another organization");
    }
}
