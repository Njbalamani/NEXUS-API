package com.nexusapi.common;

import java.time.Duration;

public interface RateLimiter {
    boolean allow(String key, int limit, Duration window);
    long remaining(String key, int limit, Duration window);
    void reset(String key);
}
