package com.nexusapi.subscriptions.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record SubscriptionRequest(@NotNull UUID apiVersionId, @NotNull UUID planId) {}
