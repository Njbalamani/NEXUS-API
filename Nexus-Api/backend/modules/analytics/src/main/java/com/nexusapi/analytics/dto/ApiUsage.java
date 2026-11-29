package com.nexusapi.analytics.dto;

public record ApiUsage(java.util.UUID apiId, String apiName, long requests, long errors, double avgLatencyMs) {}
