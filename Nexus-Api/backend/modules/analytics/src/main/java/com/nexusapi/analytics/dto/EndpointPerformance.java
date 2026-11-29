package com.nexusapi.analytics.dto;

public record EndpointPerformance(String method, String path, long requests, long errors,
                                  double avgLatencyMs, long p95LatencyMs) {}
