package com.nexusapi.subscriptions.dto;

import java.time.Instant;
import java.util.UUID;

public record SubscriptionResponse(UUID id, UUID organizationId, UUID apiVersionId, String apiName, String version,
                                   UUID planId, String planName, String status, Instant requestedAt,
                                   Instant approvedAt, Instant expiresAt, String rejectionReason) {}
