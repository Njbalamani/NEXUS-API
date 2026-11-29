package com.nexusapi.analytics.dto;

import java.time.Instant;

public record SummaryResponse(long totalRequests, long successfulRequests, long failedRequests, double errorRate,
                              double avgLatencyMs, long p95LatencyMs, long uniqueApis,
                              Instant from, Instant to) {}
