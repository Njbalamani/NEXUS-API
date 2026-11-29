package com.nexusapi.admin.dto;

import java.time.Instant;
import java.util.UUID;

public record PlatformSummary(long organizations, long users, long apis, long publishedApis,
                              long subscriptions, long pendingSubscriptions, long apiKeys,
                              long requestsLast24Hours, double errorRateLast24Hours, Instant generatedAt) {}
