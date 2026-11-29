package com.nexusapi.platform.ratelimit;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRateLimiterTest {
    @Test
    void allowsOnlyConfiguredNumberOfRequests() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter();
        Duration window = Duration.ofMinutes(1);
        assertTrue(limiter.allow("client", 2, window));
        assertTrue(limiter.allow("client", 2, window));
        assertFalse(limiter.allow("client", 2, window));
    }

    @Test
    void resetClearsWindow() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter();
        Duration window = Duration.ofMinutes(1);
        assertTrue(limiter.allow("client", 1, window));
        assertFalse(limiter.allow("client", 1, window));
        limiter.reset("client");
        assertTrue(limiter.allow("client", 1, window));
    }

    @Test
    void rejectsNonPositiveLimit() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter();
        assertFalse(limiter.allow("client", 0, Duration.ofSeconds(10)));
    }
}
