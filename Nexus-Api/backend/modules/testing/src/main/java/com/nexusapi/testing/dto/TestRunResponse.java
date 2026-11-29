package com.nexusapi.testing.dto;

import java.time.Instant;
import java.util.UUID;

public record TestRunResponse(UUID id, UUID apiVersionId, String method, String path, Integer expectedStatus,
                              Integer actualStatus, String responseBody, long latencyMs, String result,
                              String validationMessage, Instant createdAt) {}
