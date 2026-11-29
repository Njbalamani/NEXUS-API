package com.nexusapi.platform.config;

import com.nexusapi.common.AuthenticatedUser;
import com.nexusapi.platform.security.JwtTokenService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class CurrentUser {
    private final JwtTokenService jwtTokenService;

    public CurrentUser(JwtTokenService jwtTokenService) {
        this.jwtTokenService = jwtTokenService;
    }

    public Optional<AuthenticatedUser> get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            Jwt jwt = jwtAuthentication.getToken();
            return Optional.of(jwtTokenService.principal(jwt));
        }
        return Optional.empty();
    }

    public AuthenticatedUser required() {
        return get().orElseThrow(() -> new com.nexusapi.common.ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication required"));
    }
}
