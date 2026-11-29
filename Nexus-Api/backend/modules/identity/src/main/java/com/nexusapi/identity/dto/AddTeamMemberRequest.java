package com.nexusapi.identity.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AddTeamMemberRequest(@NotNull UUID userId, String teamRole) {}
