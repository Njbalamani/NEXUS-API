package com.nexusapi.identity.controller;

import com.nexusapi.identity.dto.OrganizationRequest;
import com.nexusapi.identity.dto.OrganizationResponse;
import com.nexusapi.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations")
public class OrganizationController {
    private final IdentityService service;

    public OrganizationController(IdentityService service) {
        this.service = service;
    }

    @GetMapping
    public List<OrganizationResponse> list() {
        return service.listOrganizations();
    }

    @GetMapping("/{id}")
    public OrganizationResponse get(@PathVariable UUID id) {
        return toResponse(service.findOrganization(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public OrganizationResponse create(@Valid @RequestBody OrganizationRequest request) {
        return toResponse(service.createOrganization(request.name(), request.domain(), request.plan()));
    }

    @PutMapping("/{id}")
    public OrganizationResponse update(@PathVariable UUID id, @Valid @RequestBody OrganizationRequest request) {
        return service.updateOrganization(id, request);
    }

    private OrganizationResponse toResponse(com.nexusapi.persistence.entity.Organization org) {
        return new OrganizationResponse(org.getId(), org.getName(), org.getSlug(), org.getDomain(), org.getPlan(),
                org.getStatus().name(), org.getCreatedAt());
    }
}
