package com.nexusapi.common;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ApiEvent(UUID eventId, String type, Instant timestamp, UUID organizationId, UUID apiId,
                       UUID apiVersionId, UUID subscriptionId, UUID apiKeyId, String method, String path,
                       int statusCode, long latencyMs, boolean success, String errorMessage,
                       Map<String, Object> details) {

    public static ApiEvent request(UUID organizationId, UUID apiId, UUID apiVersionId, UUID subscriptionId,
                                   UUID apiKeyId, String method, String path, int statusCode, long latencyMs,
                                   boolean success, String errorMessage, Map<String, Object> details) {
        return new ApiEvent(UUID.randomUUID(), "API_REQUEST", Instant.now(), organizationId, apiId, apiVersionId,
                subscriptionId, apiKeyId, method, path, statusCode, latencyMs, success, errorMessage,
                details == null ? Map.of() : Map.copyOf(details));
    }
}
