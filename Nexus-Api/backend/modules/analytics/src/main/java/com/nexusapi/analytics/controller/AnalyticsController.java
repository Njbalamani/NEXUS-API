package com.nexusapi.analytics.controller;

import com.nexusapi.analytics.dto.*;
import com.nexusapi.analytics.service.AnalyticsService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {
    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public SummaryResponse summary(@RequestParam(required = false) String from,
                                   @RequestParam(required = false) String to,
                                   @RequestParam(required = false) UUID apiId) {
        return service.summary(from, to, apiId);
    }

    @GetMapping("/trend")
    public List<TrendPoint> trend(@RequestParam(required = false) String from,
                                  @RequestParam(required = false) String to,
                                  @RequestParam(required = false) UUID apiId) {
        return service.trend(from, to, apiId);
    }

    @GetMapping("/endpoints")
    public List<EndpointPerformance> endpoints(@RequestParam(required = false) String from,
                                               @RequestParam(required = false) String to,
                                               @RequestParam(required = false) UUID apiId) {
        return service.endpoints(from, to, apiId);
    }

    @GetMapping("/apis")
    public List<ApiUsage> apis(@RequestParam(required = false) String from, @RequestParam(required = false) String to) {
        return service.apiUsage(from, to);
    }

    @GetMapping("/recent")
    public List<RecentRequest> recent(@RequestParam(required = false) String from,
                                      @RequestParam(required = false) String to,
                                      @RequestParam(defaultValue = "50") int limit) {
        return service.recent(from, to, limit);
    }

    @GetMapping(value = "/usage-report", produces = "text/csv")
    public ResponseEntity<String> report(@RequestParam(required = false) String from,
                                         @RequestParam(required = false) String to) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=nexusapi-usage-report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(service.usageReport(from, to));
    }
}
