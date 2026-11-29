package com.nexusapi.identity.dto;

public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn,
                            String scope, String email, String role) {
    public static TokenResponse of(String access, String refresh, long expiresIn, String email, String role) {
        return new TokenResponse(access, refresh, "Bearer", expiresIn, null, email, role);
    }
}
