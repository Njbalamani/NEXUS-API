package com.nexusapi.identity.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record OAuthClientRequest(@NotBlank String name, String scopes, UUID organizationId) {}
