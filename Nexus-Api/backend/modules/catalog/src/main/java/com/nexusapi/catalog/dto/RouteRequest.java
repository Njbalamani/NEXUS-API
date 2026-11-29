package com.nexusapi.catalog.dto;

import com.nexusapi.common.enums.AuthType;
import jakarta.validation.constraints.NotBlank;

public record RouteRequest(@NotBlank String name, @NotBlank String path, String methods,
                           @NotBlank String targetUrl, String canaryUrl, int canaryWeight,
                           AuthType authType, int rateLimit, String requiredQueryParams) {}
