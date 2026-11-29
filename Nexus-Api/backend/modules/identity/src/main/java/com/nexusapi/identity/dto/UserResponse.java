package com.nexusapi.identity.dto;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(UUID id, UUID organizationId, String email, String fullName, String role,
                           String status, Instant createdAt) {}
