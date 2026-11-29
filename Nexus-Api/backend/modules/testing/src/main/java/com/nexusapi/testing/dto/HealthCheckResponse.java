package com.nexusapi.testing.dto;

import java.util.UUID;

public record HealthCheckResponse(UUID apiVersionId, String method, String endpoint, Integer statusCode,
                                  long latencyMs, boolean healthy, String message) {}
