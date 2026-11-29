package com.nexusapi.testing.controller;

import com.nexusapi.testing.dto.HealthCheckResponse;
import com.nexusapi.testing.dto.TestRunRequest;
import com.nexusapi.testing.dto.TestRunResponse;
import com.nexusapi.testing.service.TestRunService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/testing")
public class TestRunController {
    private final TestRunService service;

    public TestRunController(TestRunService service) {
        this.service = service;
    }

    @PostMapping("/runs")
    @ResponseStatus(HttpStatus.CREATED)
    public TestRunResponse run(@Valid @RequestBody TestRunRequest request) {
        return service.execute(request);
    }

    @GetMapping("/runs")
    public List<TestRunResponse> history(@RequestParam(required = false) UUID apiVersionId) {
        return service.history(apiVersionId);
    }

    @GetMapping("/runs/{id}")
    public TestRunResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping("/health")
    public List<HealthCheckResponse> health(@RequestParam UUID apiVersionId) {
        return service.health(apiVersionId);
    }
}
