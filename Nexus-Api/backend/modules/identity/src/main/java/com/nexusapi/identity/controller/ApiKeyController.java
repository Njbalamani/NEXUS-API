package com.nexusapi.identity.controller;

import com.nexusapi.identity.dto.ApiKeyRequest;
import com.nexusapi.identity.dto.ApiKeyResponse;
import com.nexusapi.identity.service.ApiKeyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/api-keys")
public class ApiKeyController {
    private final ApiKeyService service;

    public ApiKeyController(ApiKeyService service) {
        this.service = service;
    }

    @GetMapping
    public List<ApiKeyResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiKeyResponse create(@Valid @RequestBody ApiKeyRequest request) {
        return service.create(request);
    }

    @PostMapping("/{id}/rotate")
    public ApiKeyResponse rotate(@PathVariable UUID id) {
        return service.rotate(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable UUID id) {
        service.revoke(id);
    }
}
