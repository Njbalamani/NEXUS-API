package com.nexusapi.catalog.dto;

import java.time.Instant;
import java.util.UUID;

public record ApiVersionResponse(UUID id, UUID apiId, String version, String basePath, String status,
                                 String changelog, Instant publishedAt, Instant createdAt, int endpointCount) {}
