package com.nexusapi.identity.service;

import com.nexusapi.common.ApiException;
import com.nexusapi.common.Roles;
import com.nexusapi.common.enums.ApiKeyStatus;
import com.nexusapi.common.enums.SubscriptionStatus;
import com.nexusapi.identity.dto.ApiKeyRequest;
import com.nexusapi.identity.dto.ApiKeyResponse;
import com.nexusapi.persistence.entity.ApiKey;
import com.nexusapi.persistence.entity.Organization;
import com.nexusapi.persistence.entity.Subscription;
import com.nexusapi.persistence.repository.ApiKeyRepository;
import com.nexusapi.persistence.repository.OrganizationRepository;
import com.nexusapi.persistence.repository.SubscriptionRepository;
import com.nexusapi.platform.audit.AuditService;
import com.nexusapi.platform.config.CurrentUser;
import com.nexusapi.platform.crypto.KeyUtil;
import com.nexusapi.platform.security.SignatureService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ApiKeyService {
    private final ApiKeyRepository keys;
    private final OrganizationRepository organizations;
    private final SubscriptionRepository subscriptions;
    private final SignatureService signatureService;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    public ApiKeyService(ApiKeyRepository keys, OrganizationRepository organizations, SubscriptionRepository subscriptions, SignatureService signatureService,
                         AuditService auditService, CurrentUser currentUser) {
        this.keys = keys;
        this.organizations = organizations;
        this.subscriptions = subscriptions;
        this.signatureService = signatureService;
        this.auditService = auditService;
        this.currentUser = currentUser;
    }

    public ApiKeyResponse create(ApiKeyRequest request) {
        var principal = currentUser.required();
        Organization org = organizations.findById(principal.organizationId())
                .orElseThrow(() -> ApiException.notFound("Organization not found"));
        Subscription subscription = null;
        if (request.subscriptionId() != null) {
            subscription = subscriptions.findById(request.subscriptionId())
                    .orElseThrow(() -> ApiException.notFound("Subscription not found"));
            if (!subscription.getOrganization().getId().equals(principal.organizationId()))
                throw ApiException.forbidden("Subscription belongs to another organization");
            if (subscription.getStatus() != SubscriptionStatus.ACTIVE)
                throw ApiException.badRequest("Subscription is not active");
        }
        String raw = KeyUtil.generateApiKey();
        ApiKey key = new ApiKey();
        key.setOrganization(org);
        key.setSubscription(subscription);
        key.setName(request.name());
        key.setKeyPrefix(KeyUtil.prefix(raw, 12));
        key.setKeyHash(KeyUtil.sha256Hex(raw));
        key.setLastFour(KeyUtil.lastFour(raw));
        key.setSigningSecretHash(KeyUtil.sha256Hex("pending"));
        key.setStatus(ApiKeyStatus.ACTIVE);
        key.setExpiresAt(parseExpiry(request.expiresAt()));
        ApiKey saved = keys.save(key);
        String signingSecret = signatureService.deriveSigningSecret(saved.getId(), saved.getKeyHash());
        saved.setSigningSecretHash(KeyUtil.sha256Hex(signingSecret));
        keys.save(saved);
        auditService.log("API_KEY_CREATED", "API_KEY", saved.getId().toString(), saved.getKeyPrefix());
        return toResponse(saved, raw, signingSecret);
    }

    public List<ApiKeyResponse> list() {
        var principal = currentUser.required();
        return keys.findByOrganizationId(principal.organizationId()).stream().map(k -> toResponse(k, null, null)).toList();
    }

    public ApiKeyResponse rotate(UUID keyId) {
        ApiKey old = ownedKey(keyId);
        ApiKeyResponse replacement = create(new ApiKeyRequest(old.getName() + " (rotated)",
                old.getSubscription() == null ? null : old.getSubscription().getId(),
                old.getExpiresAt() == null ? null : old.getExpiresAt().toString()));
        ApiKey fresh = keys.findById(UUID.fromString(replacement.id().toString()))
                .orElseThrow(() -> ApiException.notFound("Rotated key not found"));
        fresh.setRotatedFrom(old);
        old.setStatus(ApiKeyStatus.REVOKED);
        old.setRevokedAt(Instant.now());
        keys.save(old);
        keys.save(fresh);
        auditService.log("API_KEY_ROTATED", "API_KEY", keyId.toString(), fresh.getKeyPrefix());
        return replacement;
    }

    public void revoke(UUID keyId) {
        ApiKey key = ownedKey(keyId);
        key.setStatus(ApiKeyStatus.REVOKED);
        key.setRevokedAt(Instant.now());
        keys.save(key);
        auditService.log("API_KEY_REVOKED", "API_KEY", keyId.toString(), key.getKeyPrefix());
    }

    public ApiKey validate(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) throw ApiException.unauthorized("API key required");
        ApiKey key = keys.findByKeyHash(KeyUtil.sha256Hex(rawKey))
                .orElseThrow(() -> ApiException.unauthorized("Invalid API key"));
        if (key.getStatus() != ApiKeyStatus.ACTIVE) throw ApiException.unauthorized("API key is revoked or expired");
        if (key.getExpiresAt() != null && key.getExpiresAt().isBefore(Instant.now())) {
            key.setStatus(ApiKeyStatus.EXPIRED);
            keys.save(key);
            throw ApiException.unauthorized("API key has expired");
        }
        key.setLastUsedAt(Instant.now());
        return keys.save(key);
    }

    public String signingSecret(ApiKey key) {
        return signatureService.deriveSigningSecret(key.getId(), key.getKeyHash());
    }

    private ApiKey ownedKey(UUID keyId) {
        var principal = currentUser.required();
        ApiKey key = keys.findById(keyId).orElseThrow(() -> ApiException.notFound("API key not found"));
        if (!principal.hasRole(Roles.ADMIN) && !key.getOrganization().getId().equals(principal.organizationId()))
            throw ApiException.forbidden("API key belongs to another organization");
        return key;
    }

    private Instant parseExpiry(String value) {
        if (value == null || value.isBlank()) return null;
        try { return Instant.parse(value); }
        catch (DateTimeParseException e) { throw ApiException.badRequest("expiresAt must be an ISO-8601 instant"); }
    }

    private ApiKeyResponse toResponse(ApiKey key, String raw, String secret) {
        return new ApiKeyResponse(key.getId(), key.getName(), key.getKeyPrefix(), key.getLastFour(), raw, secret,
                key.getStatus().name(), key.getSubscription() == null ? null : key.getSubscription().getId(),
                key.getCreatedAt(), key.getExpiresAt(), key.getLastUsedAt());
    }
}
