package com.nexusapi.identity.controller;

import com.nexusapi.identity.dto.ProjectRequest;
import com.nexusapi.identity.dto.ProjectResponse;
import com.nexusapi.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/projects")
public class ProjectController {
    private final IdentityService service;

    public ProjectController(IdentityService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProjectResponse> list(@PathVariable UUID organizationId) {
        return service.listProjects(organizationId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(@PathVariable UUID organizationId, @Valid @RequestBody ProjectRequest request) {
        return service.createProject(organizationId, request);
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID organizationId, @PathVariable UUID projectId) {
        service.deleteProject(organizationId, projectId);
    }
}
