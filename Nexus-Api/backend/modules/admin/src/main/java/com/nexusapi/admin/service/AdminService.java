package com.nexusapi.admin.service;

import com.nexusapi.admin.dto.AuditLogResponse;
import com.nexusapi.admin.dto.OrganizationStatusRequest;
import com.nexusapi.admin.dto.PlatformSummary;
import com.nexusapi.analytics.dto.SummaryResponse;
import com.nexusapi.analytics.service.AnalyticsService;
import com.nexusapi.catalog.service.CatalogService;
import com.nexusapi.common.ApiException;
import com.nexusapi.common.enums.AccountStatus;
import com.nexusapi.common.enums.ApiLifecycle;
import com.nexusapi.common.enums.SubscriptionStatus;
import com.nexusapi.identity.dto.OrganizationRequest;
import com.nexusapi.identity.dto.OrganizationResponse;
import com.nexusapi.identity.service.IdentityService;
import com.nexusapi.persistence.entity.AuditLog;
import com.nexusapi.persistence.entity.Organization;
import com.nexusapi.persistence.repository.*;
import com.nexusapi.platform.audit.AuditService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class AdminService {
    private final OrganizationRepository organizations;
    private final UserRepository users;
    private final ApiRepository apis;
    private final SubscriptionRepository subscriptions;
    private final ApiKeyRepository apiKeys;
    private final AuditLogRepository auditLogs;
    private final IdentityService identityService;
    private final CatalogService catalogService;
    private final AnalyticsService analyticsService;
    private final AuditService auditService;

    public AdminService(OrganizationRepository organizations, UserRepository users, ApiRepository apis,
                        SubscriptionRepository subscriptions, ApiKeyRepository apiKeys, AuditLogRepository auditLogs,
                        IdentityService identityService, CatalogService catalogService,
                        AnalyticsService analyticsService, AuditService auditService) {
        this.organizations = organizations;
        this.users = users;
        this.apis = apis;
        this.subscriptions = subscriptions;
        this.apiKeys = apiKeys;
        this.auditLogs = auditLogs;
        this.identityService = identityService;
        this.catalogService = catalogService;
        this.analyticsService = analyticsService;
        this.auditService = auditService;
    }

    public PlatformSummary summary() {
        SummaryResponse analytics = analyticsService.summary(null, null, null);
        return new PlatformSummary(organizations.count(), users.count(), apis.count(),
                apis.findByStatus(ApiLifecycle.PUBLISHED).size(), subscriptions.count(),
                subscriptions.findByStatus(SubscriptionStatus.PENDING).size(), apiKeys.count(),
                analytics.totalRequests(), analytics.errorRate(), Instant.now());
    }

    public List<OrganizationResponse> organizations() {
        return identityService.listOrganizations();
    }

    public OrganizationResponse createOrganization(OrganizationRequest request) {
        return toResponse(identityService.createOrganization(request.name(), request.domain(), request.plan()));
    }

    public OrganizationResponse updateOrganizationStatus(UUID id, OrganizationStatusRequest request) {
        Organization org = organizations.findById(id).orElseThrow(() -> ApiException.notFound("Organization not found"));
        try { org.setStatus(AccountStatus.valueOf(request.status().toUpperCase(Locale.ROOT))); }
        catch (IllegalArgumentException e) { throw ApiException.badRequest("Invalid organization status"); }
        organizations.save(org);
        auditService.log("ORGANIZATION_STATUS_UPDATED", "ORGANIZATION", id.toString(), org.getStatus().name());
        return toResponse(org);
    }

    public List<AuditLogResponse> auditLogs(int page, int size) {
        return auditLogs.findAllByOrderByTimestampDesc(PageRequest.of(Math.max(0, page), Math.min(200, Math.max(1, size))))
                .stream().map(this::toResponse).toList();
    }

    public void governApi(java.util.UUID versionId, String action) {
        switch (action == null ? "" : action.toLowerCase(Locale.ROOT)) {
            case "publish" -> catalogService.publishVersion(versionId);
            case "deprecate" -> catalogService.deprecateVersion(versionId);
            default -> throw ApiException.badRequest("Unknown governance action");
        }
    }

    private OrganizationResponse toResponse(Organization org) {
        return new OrganizationResponse(org.getId(), org.getName(), org.getSlug(), org.getDomain(), org.getPlan(),
                org.getStatus().name(), org.getCreatedAt());
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getActorId(), log.getActorEmail(), log.getAction(),
                log.getResourceType(), log.getResourceId(), log.getDetails(), log.getTimestamp());
    }
}
