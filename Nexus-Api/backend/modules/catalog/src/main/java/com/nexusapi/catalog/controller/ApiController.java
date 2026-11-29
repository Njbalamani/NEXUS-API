package com.nexusapi.catalog.controller;

import com.nexusapi.catalog.dto.*;
import com.nexusapi.catalog.service.CatalogService;
import com.nexusapi.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/apis")
public class ApiController {
    private final CatalogService service;

    public ApiController(CatalogService service) {
        this.service = service;
    }

    @GetMapping("/discover")
    public PageResponse<ApiResponse> discover(@RequestParam(defaultValue = "") String query,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "12") int size) {
        return service.discover(query, page, size);
    }

    @GetMapping("/mine")
    public List<ApiResponse> mine() {
        return service.listMine();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse create(@Valid @RequestBody ApiRequest request) {
        return service.createApi(request);
    }

    @GetMapping("/{id}")
    public ApiResponse get(@PathVariable UUID id) {
        return service.getApi(id);
    }

    @PutMapping("/{id}")
    public ApiResponse update(@PathVariable UUID id, @Valid @RequestBody ApiRequest request) {
        return service.updateApi(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.deleteApi(id);
    }

    @PostMapping("/{apiId}/versions")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiVersionResponse createVersion(@PathVariable UUID apiId, @Valid @RequestBody ApiVersionRequest request) {
        return service.createVersion(apiId, request);
    }

    @GetMapping("/{apiId}/versions")
    public List<ApiVersionResponse> versions(@PathVariable UUID apiId) {
        return service.listVersions(apiId);
    }

    @GetMapping("/{apiId}/versions/{versionId}")
    public ApiVersionResponse version(@PathVariable UUID apiId, @PathVariable UUID versionId) {
        return service.getVersion(versionId);
    }

    @GetMapping("/{apiId}/versions/{versionId}/spec")
    public String spec(@PathVariable UUID apiId, @PathVariable UUID versionId) {
        return service.getSpec(versionId);
    }

    @GetMapping("/{apiId}/versions/{versionId}/endpoints")
    public List<EndpointResponse> endpoints(@PathVariable UUID apiId, @PathVariable UUID versionId) {
        return service.endpoints(versionId);
    }

    @PostMapping("/{apiId}/versions/{versionId}/publish")
    public ApiVersionResponse publish(@PathVariable UUID apiId, @PathVariable UUID versionId) {
        return service.publishVersion(versionId);
    }

    @PostMapping("/{apiId}/versions/{versionId}/deprecate")
    public ApiVersionResponse deprecate(@PathVariable UUID apiId, @PathVariable UUID versionId) {
        return service.deprecateVersion(versionId);
    }

    @PostMapping("/{apiId}/versions/{versionId}/plans")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanResponse createPlan(@PathVariable UUID apiId, @PathVariable UUID versionId,
                                   @Valid @RequestBody PlanRequest request) {
        return service.createPlan(versionId, request);
    }

    @GetMapping("/{apiId}/versions/{versionId}/plans")
    public List<PlanResponse> plans(@PathVariable UUID apiId, @PathVariable UUID versionId) {
        return service.listPlans(versionId);
    }

    @PostMapping("/{apiId}/versions/{versionId}/routes")
    @ResponseStatus(HttpStatus.CREATED)
    public RouteResponse createRoute(@PathVariable UUID apiId, @PathVariable UUID versionId,
                                     @Valid @RequestBody RouteRequest request) {
        return service.createRoute(versionId, request);
    }

    @GetMapping("/{apiId}/versions/{versionId}/routes")
    public List<RouteResponse> routes(@PathVariable UUID apiId, @PathVariable UUID versionId) {
        return service.listRoutes(versionId);
    }

    @PutMapping("/{apiId}/versions/{versionId}/routes/{routeId}")
    public RouteResponse updateRoute(@PathVariable UUID apiId, @PathVariable UUID versionId,
                                     @PathVariable UUID routeId, @Valid @RequestBody RouteRequest request) {
        return service.updateRoute(versionId, routeId, request);
    }

    @DeleteMapping("/{apiId}/versions/{versionId}/routes/{routeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoute(@PathVariable UUID apiId, @PathVariable UUID versionId, @PathVariable UUID routeId) {
        service.deleteRoute(versionId, routeId);
    }
}
