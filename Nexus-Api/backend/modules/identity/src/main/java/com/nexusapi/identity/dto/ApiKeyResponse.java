package com.nexusapi.identity.dto;

import java.time.Instant;
import java.util.UUID;

public record ApiKeyResponse(UUID id, String name, String keyPrefix, String lastFour, String key,
                             String signingSecret, String status, UUID subscriptionId, Instant createdAt,
                             Instant expiresAt, Instant lastUsedAt) {}
