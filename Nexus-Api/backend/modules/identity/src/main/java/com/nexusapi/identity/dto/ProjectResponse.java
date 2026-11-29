package com.nexusapi.identity.dto;

import java.time.Instant;
import java.util.UUID;

public record ProjectResponse(UUID id, UUID organizationId, UUID teamId, String name, String description,
                              String environment, Instant createdAt) {}
