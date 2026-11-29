package com.nexusapi.common;

import java.time.Instant;
import java.util.UUID;

public record AuditEvent(UUID eventId, Instant timestamp, UUID actorId, String actorEmail, String action,
                         String resourceType, String resourceId, String details) {}
