package com.nexusapi.catalog.dto;

import java.util.UUID;

public record PlanResponse(UUID id, UUID apiVersionId, String name, String description, int rateLimit,
                           int quotaPerMonth, long priceCents, String interval) {}
