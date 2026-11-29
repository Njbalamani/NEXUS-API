package com.nexusapi.identity.controller;

import com.nexusapi.identity.dto.*;
import com.nexusapi.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/teams")
public class TeamController {
    private final IdentityService service;

    public TeamController(IdentityService service) {
        this.service = service;
    }

    @GetMapping
    public List<TeamResponse> list(@PathVariable UUID organizationId) {
        return service.listTeams(organizationId);
    }

    @PostMapping
    public TeamResponse create(@PathVariable UUID organizationId, @Valid @RequestBody TeamRequest request) {
        return service.createTeam(organizationId, request);
    }

    @PostMapping("/{teamId}/members")
    public void addMember(@PathVariable UUID organizationId, @PathVariable UUID teamId,
                          @Valid @RequestBody AddTeamMemberRequest request) {
        service.addTeamMember(organizationId, teamId, request);
    }

    @GetMapping("/{teamId}/members")
    public List<UserResponse> members(@PathVariable UUID organizationId, @PathVariable UUID teamId) {
        return service.listTeamMembers(organizationId, teamId);
    }

    @DeleteMapping("/{teamId}/members/{userId}")
    public void removeMember(@PathVariable UUID organizationId, @PathVariable UUID teamId, @PathVariable UUID userId) {
        service.removeTeamMember(organizationId, teamId, userId);
    }
}
