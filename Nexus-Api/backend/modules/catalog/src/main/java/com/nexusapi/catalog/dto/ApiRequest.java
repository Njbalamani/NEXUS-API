package com.nexusapi.catalog.dto;

import com.nexusapi.common.enums.Visibility;
import jakarta.validation.constraints.NotBlank;

public record ApiRequest(@NotBlank String name, String slug, String description, String category,
                         Visibility visibility, String documentation) {}
