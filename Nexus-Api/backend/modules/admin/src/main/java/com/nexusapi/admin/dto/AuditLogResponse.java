package com.nexusapi.admin.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(UUID id, UUID actorId, String actorEmail, String action, String resourceType,
                               String resourceId, String details, Instant timestamp) {}
