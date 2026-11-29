package com.nexusapi.catalog.dto;

import com.nexusapi.common.enums.BillingInterval;
import jakarta.validation.constraints.NotBlank;

public record PlanRequest(@NotBlank String name, String description, int rateLimit, int quotaPerMonth,
                          long priceCents, BillingInterval interval) {}
