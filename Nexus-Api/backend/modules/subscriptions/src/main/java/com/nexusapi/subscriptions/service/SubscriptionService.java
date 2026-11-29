package com.nexusapi.subscriptions.service;

import com.nexusapi.common.ApiException;
import com.nexusapi.common.Roles;
import com.nexusapi.common.enums.ApiLifecycle;
import com.nexusapi.common.enums.BillingInterval;
import com.nexusapi.common.enums.SubscriptionStatus;
import com.nexusapi.persistence.entity.*;
import com.nexusapi.persistence.repository.*;
import com.nexusapi.platform.audit.AuditService;
import com.nexusapi.platform.config.CurrentUser;
import com.nexusapi.subscriptions.dto.ApprovalRequest;
import com.nexusapi.subscriptions.dto.SubscriptionRequest;
import com.nexusapi.subscriptions.dto.SubscriptionResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class SubscriptionService {
    private final SubscriptionRepository subscriptions;
    private final ApiVersionRepository versions;
    private final ApiPlanRepository plans;
    private final OrganizationRepository organizations;
    private final UserRepository users;
    private final ApiRequestLogRepository requestLogs;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    public SubscriptionService(SubscriptionRepository subscriptions, ApiVersionRepository versions, ApiPlanRepository plans,
                               OrganizationRepository organizations, UserRepository users,
                               ApiRequestLogRepository requestLogs, AuditService auditService, CurrentUser currentUser) {
        this.subscriptions = subscriptions;
        this.versions = versions;
        this.plans = plans;
        this.organizations = organizations;
        this.users = users;
        this.requestLogs = requestLogs;
        this.auditService = auditService;
        this.currentUser = currentUser;
    }

    public SubscriptionResponse request(SubscriptionRequest request) {
        var principal = currentUser.required();
        Organization org = organizations.findById(principal.organizationId())
                .orElseThrow(() -> ApiException.notFound("Organization not found"));
        ApiVersion version = versions.findById(request.apiVersionId())
                .orElseThrow(() -> ApiException.notFound("API version not found"));
        if (version.getStatus() != ApiLifecycle.PUBLISHED) throw ApiException.badRequest("API version is not published");
        ApiPlan plan = plans.findById(request.planId()).orElseThrow(() -> ApiException.notFound("Plan not found"));
        if (!plan.getApiVersion().getId().equals(version.getId())) throw ApiException.badRequest("Plan does not belong to this API version");
        if (subscriptions.existsByOrganizationIdAndApiVersionIdAndStatus(org.getId(), version.getId(), SubscriptionStatus.ACTIVE)
                || subscriptions.existsByOrganizationIdAndApiVersionIdAndStatus(org.getId(), version.getId(), SubscriptionStatus.PENDING))
            throw ApiException.conflict("Active or pending subscription already exists");
        Subscription subscription = new Subscription();
        subscription.setOrganization(org);
        subscription.setApiVersion(version);
        subscription.setPlan(plan);
        subscription.setStatus(SubscriptionStatus.PENDING);
        Subscription saved = subscriptions.save(subscription);
        auditService.log("SUBSCRIPTION_REQUESTED", "SUBSCRIPTION", saved.getId().toString(), version.getVersion());
        return toResponse(saved);
    }

    public List<SubscriptionResponse> mine() {
        return subscriptions.findByOrganizationId(currentUser.required().organizationId()).stream().map(this::toResponse).toList();
    }

    public List<SubscriptionResponse> list(String status) {
        requireAdmin();
        List<Subscription> list = status == null || status.isBlank()
                ? subscriptions.findAll()
                : subscriptions.findByStatus(parseStatus(status));
        return list.stream().map(this::toResponse).toList();
    }

    public List<SubscriptionResponse> pending() {
        requireAdmin();
        return subscriptions.findByStatus(SubscriptionStatus.PENDING).stream().map(this::toResponse).toList();
    }

    public SubscriptionResponse decide(UUID id, ApprovalRequest request) {
        requireAdmin();
        Subscription subscription = find(id);
        if (subscription.getStatus() != SubscriptionStatus.PENDING) throw ApiException.badRequest("Subscription is not pending");
        boolean approved = Boolean.TRUE.equals(request.approved());
        if (approved) {
            subscription.setStatus(SubscriptionStatus.ACTIVE);
            subscription.setApprovedAt(Instant.now());
            subscription.setApprovedBy(users.findById(currentUser.required().userId()).orElse(null));
            subscription.setExpiresAt(expiry(subscription.getPlan().getInterval()));
            subscription.setRejectionReason(null);
        } else {
            subscription.setStatus(SubscriptionStatus.REJECTED);
            subscription.setRejectionReason(request.reason() == null ? "Rejected by administrator" : request.reason());
        }
        subscriptions.save(subscription);
        auditService.log(approved ? "SUBSCRIPTION_APPROVED" : "SUBSCRIPTION_REJECTED", "SUBSCRIPTION",
                id.toString(), subscription.getOrganization().getName());
        return toResponse(subscription);
    }

    public SubscriptionResponse cancel(UUID id) {
        var principal = currentUser.required();
        Subscription subscription = find(id);
        if (!principal.hasRole(Roles.ADMIN) && !subscription.getOrganization().getId().equals(principal.organizationId()))
            throw ApiException.forbidden("Subscription belongs to another organization");
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscription.setCancelledAt(Instant.now());
        subscriptions.save(subscription);
        auditService.log("SUBSCRIPTION_CANCELLED", "SUBSCRIPTION", id.toString(), subscription.getApiVersion().getVersion());
        return toResponse(subscription);
    }

    public SubscriptionResponse suspend(UUID id) {
        requireAdmin();
        Subscription subscription = find(id);
        subscription.setStatus(SubscriptionStatus.SUSPENDED);
        subscriptions.save(subscription);
        auditService.log("SUBSCRIPTION_SUSPENDED", "SUBSCRIPTION", id.toString(), subscription.getApiVersion().getVersion());
        return toResponse(subscription);
    }

    public Subscription find(UUID id) {
        return subscriptions.findById(id).orElseThrow(() -> ApiException.notFound("Subscription not found"));
    }

    public Subscription active(UUID organizationId, UUID apiVersionId) {
        return subscriptions.findByOrganizationIdAndStatus(organizationId, SubscriptionStatus.ACTIVE).stream()
                .filter(s -> s.getApiVersion().getId().equals(apiVersionId))
                .findFirst().orElse(null);
    }

    public void ensureQuota(Subscription subscription) {
        if (subscription == null) return;
        Instant monthStart = LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        long used = requestLogs.findByOrganizationIdAndTimestampBetween(subscription.getOrganization().getId(), monthStart, Instant.now()).size();
        if (used >= subscription.getPlan().getQuotaPerMonth())
            throw new ApiException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "QUOTA_EXCEEDED",
                    "Monthly quota of " + subscription.getPlan().getQuotaPerMonth() + " requests exceeded");
    }

    private Instant expiry(BillingInterval interval) {
        Instant now = Instant.now();
        return switch (interval) {
            case MONTHLY -> now.plusSeconds(30L * 86400);
            case YEARLY -> now.plusSeconds(365L * 86400);
            case ONE_TIME -> null;
        };
    }

    private SubscriptionStatus parseStatus(String status) {
        try { return SubscriptionStatus.valueOf(status.toUpperCase()); }
        catch (IllegalArgumentException e) { throw ApiException.badRequest("Invalid subscription status"); }
    }

    private void requireAdmin() {
        if (!currentUser.required().hasRole(Roles.ADMIN)) throw ApiException.forbidden("Administrator role required");
    }

    private SubscriptionResponse toResponse(Subscription s) {
        return new SubscriptionResponse(s.getId(), s.getOrganization().getId(), s.getApiVersion().getId(),
                s.getApiVersion().getApi().getName(), s.getApiVersion().getVersion(), s.getPlan().getId(),
                s.getPlan().getName(), s.getStatus().name(), s.getRequestedAt(), s.getApprovedAt(),
                s.getExpiresAt(), s.getRejectionReason());
    }
}
