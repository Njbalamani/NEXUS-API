package com.nexusapi.common;

import java.util.Set;
import java.util.UUID;

public record AuthenticatedUser(UUID userId, UUID organizationId, String email, Set<String> roles) {
    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }
}
