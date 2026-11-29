package com.nexusapi.identity.dto;

import java.time.Instant;
import java.util.UUID;

public record OrganizationResponse(UUID id, String name, String slug, String domain, String plan,
                                   String status, Instant createdAt) {}
