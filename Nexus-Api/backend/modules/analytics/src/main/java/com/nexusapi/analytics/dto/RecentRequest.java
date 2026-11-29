package com.nexusapi.analytics.dto;

import java.time.Instant;
import java.util.UUID;

public record RecentRequest(UUID id, UUID apiId, String method, String path, int statusCode, long latencyMs,
                            boolean success, Instant timestamp, UUID organizationId) {}
