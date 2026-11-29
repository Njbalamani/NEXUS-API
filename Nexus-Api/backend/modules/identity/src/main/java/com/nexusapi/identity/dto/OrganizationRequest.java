package com.nexusapi.identity.dto;

import jakarta.validation.constraints.NotBlank;

public record OrganizationRequest(@NotBlank String name, String domain, String plan) {}
