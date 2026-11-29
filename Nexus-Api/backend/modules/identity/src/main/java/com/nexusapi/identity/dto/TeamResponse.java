package com.nexusapi.identity.dto;

import java.time.Instant;
import java.util.UUID;

public record TeamResponse(UUID id, UUID organizationId, String name, String description, Instant createdAt) {}
