package com.nexusapi.identity.dto;

import java.time.Instant;
import java.util.UUID;

public record OAuthClientResponse(UUID id, String clientId, String clientSecret, String scopes,
                                  boolean enabled, Instant createdAt) {}
