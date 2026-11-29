package com.nexusapi.identity.controller;

import com.nexusapi.identity.dto.OAuthTokenRequest;
import com.nexusapi.identity.dto.TokenResponse;
import com.nexusapi.identity.service.AuthService;
import org.springframework.web.bind.annotation.*;

@RestController
public class OAuthTokenController {
    private final AuthService authService;

    public OAuthTokenController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping(value = "/oauth/token", consumes = "application/x-www-form-urlencoded")
    public TokenResponse token(@ModelAttribute OAuthTokenRequest request) {
        return authService.oauthToken(request);
    }

    @PostMapping(value = "/oauth/token", consumes = "application/json")
    public TokenResponse tokenJson(@RequestBody OAuthTokenRequest request) {
        return authService.oauthToken(request);
    }
}
