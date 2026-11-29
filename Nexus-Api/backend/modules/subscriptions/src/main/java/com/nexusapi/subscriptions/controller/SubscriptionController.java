package com.nexusapi.subscriptions.controller;

import com.nexusapi.subscriptions.dto.ApprovalRequest;
import com.nexusapi.subscriptions.dto.SubscriptionRequest;
import com.nexusapi.subscriptions.dto.SubscriptionResponse;
import com.nexusapi.subscriptions.service.SubscriptionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/subscriptions")
public class SubscriptionController {
    private final SubscriptionService service;

    public SubscriptionController(SubscriptionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubscriptionResponse request(@Valid @RequestBody SubscriptionRequest request) {
        return service.request(request);
    }

    @GetMapping("/mine")
    public List<SubscriptionResponse> mine() {
        return service.mine();
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SubscriptionResponse> pending() {
        return service.pending();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<SubscriptionResponse> list(@RequestParam(required = false) String status) {
        return service.list(status);
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasRole('ADMIN')")
    public SubscriptionResponse decide(@PathVariable UUID id, @RequestBody ApprovalRequest request) {
        return service.decide(id, request);
    }

    @PostMapping("/{id}/cancel")
    public SubscriptionResponse cancel(@PathVariable UUID id) {
        return service.cancel(id);
    }

    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    public SubscriptionResponse suspend(@PathVariable UUID id) {
        return service.suspend(id);
    }
}
