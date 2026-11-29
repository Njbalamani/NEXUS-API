package com.nexusapi.identity.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record ApiKeyRequest(@NotBlank String name, UUID subscriptionId, String expiresAt) {}
