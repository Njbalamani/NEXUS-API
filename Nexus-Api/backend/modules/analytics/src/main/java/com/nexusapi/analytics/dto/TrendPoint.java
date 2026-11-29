package com.nexusapi.analytics.dto;

import java.time.Instant;

public record TrendPoint(Instant bucket, long requests, long errors, double avgLatencyMs) {}
