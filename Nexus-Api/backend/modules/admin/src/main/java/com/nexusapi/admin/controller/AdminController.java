package com.nexusapi.admin.controller;

import com.nexusapi.admin.dto.AuditLogResponse;
import com.nexusapi.admin.dto.OrganizationStatusRequest;
import com.nexusapi.admin.dto.PlatformSummary;
import com.nexusapi.admin.service.AdminService;
import com.nexusapi.catalog.dto.RouteRequest;
import com.nexusapi.catalog.dto.RouteResponse;
import com.nexusapi.catalog.service.CatalogService;
import com.nexusapi.identity.dto.OrganizationRequest;
import com.nexusapi.identity.dto.OrganizationResponse;
import com.nexusapi.subscriptions.dto.SubscriptionResponse;
import com.nexusapi.subscriptions.service.SubscriptionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final AdminService admin;
    private final SubscriptionService subscriptions;
    private final CatalogService catalog;

    public AdminController(AdminService admin, SubscriptionService subscriptions, CatalogService catalog) {
        this.admin = admin;
        this.subscriptions = subscriptions;
        this.catalog = catalog;
    }

    @GetMapping("/summary")
    public PlatformSummary summary() {
        return admin.summary();
    }

    @GetMapping("/organizations")
    public List<OrganizationResponse> organizations() {
        return admin.organizations();
    }

    @PostMapping("/organizations")
    public OrganizationResponse createOrganization(@Valid @RequestBody OrganizationRequest request) {
        return admin.createOrganization(request);
    }

    @PatchMapping("/organizations/{id}/status")
    public OrganizationResponse organizationStatus(@PathVariable UUID id, @Valid @RequestBody OrganizationStatusRequest request) {
        return admin.updateOrganizationStatus(id, request);
    }

    @GetMapping("/subscriptions")
    public List<SubscriptionResponse> subscriptions(@RequestParam(required = false) String status) {
        return subscriptions.list(status);
    }

    @GetMapping("/audit-logs")
    public List<AuditLogResponse> auditLogs(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "50") int size) {
        return admin.auditLogs(page, size);
    }

    @PostMapping("/apis/{versionId}/governance")
    public void govern(@PathVariable UUID versionId, @RequestParam String action) {
        admin.governApi(versionId, action);
    }

    @GetMapping("/apis/{versionId}/routes")
    public List<RouteResponse> routes(@PathVariable UUID versionId) {
        return catalog.listRoutes(versionId);
    }

    @PostMapping("/apis/{versionId}/routes")
    public RouteResponse createRoute(@PathVariable UUID versionId, @Valid @RequestBody RouteRequest request) {
        return catalog.createRoute(versionId, request);
    }
}
