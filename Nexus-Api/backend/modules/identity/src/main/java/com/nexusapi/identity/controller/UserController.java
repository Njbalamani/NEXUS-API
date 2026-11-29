package com.nexusapi.identity.controller;

import com.nexusapi.identity.dto.CreateUserRequest;
import com.nexusapi.identity.dto.UpdateUserRequest;
import com.nexusapi.identity.dto.UserResponse;
import com.nexusapi.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/users")
public class UserController {
    private final IdentityService service;

    public UserController(IdentityService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserResponse> list(@PathVariable UUID organizationId) {
        return service.listUsers(organizationId);
    }

    @PostMapping
    public UserResponse create(@PathVariable UUID organizationId, @Valid @RequestBody CreateUserRequest request) {
        return service.createUser(organizationId, request);
    }

    @PatchMapping("/{userId}")
    public UserResponse update(@PathVariable UUID organizationId, @PathVariable UUID userId,
                               @RequestBody UpdateUserRequest request) {
        return service.updateUser(organizationId, userId, request);
    }
}
