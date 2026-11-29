package com.nexusapi.catalog.dto;

import java.util.UUID;

public record RouteResponse(UUID id, UUID apiVersionId, String name, String path, String methods,
                            String targetUrl, String canaryUrl, int canaryWeight, String authType,
                            int rateLimit, String requiredQueryParams, String status) {}
