package com.nexusapi.platform.ratelimit;

import com.nexusapi.common.RateLimiter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ConditionalOnProperty(prefix = "nexus.infrastructure", name = "redis", havingValue = "false", matchIfMissing = true)
public class InMemoryRateLimiter implements RateLimiter {
    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    @Override
    public boolean allow(String key, int limit, Duration window) {
        if (limit <= 0) return false;
        long now = System.currentTimeMillis();
        long cutoff = now - window.toMillis();
        Deque<Long> timestamps = windows.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoff) timestamps.pollFirst();
            if (timestamps.size() >= limit) return false;
            timestamps.addLast(now);
            return true;
        }
    }

    @Override
    public long remaining(String key, int limit, Duration window) {
        long now = System.currentTimeMillis();
        long cutoff = now - window.toMillis();
        Deque<Long> timestamps = windows.get(key);
        if (timestamps == null) return limit;
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoff) timestamps.pollFirst();
            return Math.max(0, limit - timestamps.size());
        }
    }

    @Override
    public void reset(String key) {
        windows.remove(key);
    }
}
