package com.nexusapi.catalog.dto;

import jakarta.validation.constraints.NotBlank;

public record ApiVersionRequest(@NotBlank String version, String basePath, @NotBlank String openApiSpec,
                                String changelog) {}
