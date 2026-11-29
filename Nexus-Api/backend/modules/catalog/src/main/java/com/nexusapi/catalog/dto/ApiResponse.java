package com.nexusapi.catalog.dto;

import java.time.Instant;
import java.util.UUID;

public record ApiResponse(UUID id, String name, String slug, String description, String category, String visibility,
                          String status, UUID providerOrganizationId, String providerOrganizationName,
                          int versionCount, Instant createdAt) {}
