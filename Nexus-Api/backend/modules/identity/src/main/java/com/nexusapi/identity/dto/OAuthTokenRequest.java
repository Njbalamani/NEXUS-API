package com.nexusapi.identity.dto;

public record OAuthTokenRequest(String grant_type, String username, String password, String refresh_token,
                                String client_id, String client_secret, String scope) {}
