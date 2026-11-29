package com.nexusapi.platform.ratelimit;

import com.nexusapi.common.RateLimiter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "nexus.infrastructure", name = "redis", havingValue = "true")
public class RedisRateLimiter implements RateLimiter {
    private static final String SCRIPT = """
            local current = redis.call('INCR', KEYS[1])
            if current == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[2]) end
            return { current, redis.call('PTTL', KEYS[1]) }
            """;
    private static final RedisScript<List> REDIS_SCRIPT = new DefaultRedisScript<>(SCRIPT, List.class);
    private final StringRedisTemplate redis;

    public RedisRateLimiter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public boolean allow(String key, int limit, Duration window) {
        if (limit <= 0) return false;
        List<?> result = redis.execute(REDIS_SCRIPT, List.of("nexus:ratelimit:" + key),
                String.valueOf(limit), String.valueOf(window.toMillis()));
        long current = result == null || result.isEmpty() ? 1L : Long.parseLong(String.valueOf(result.get(0)));
        return current <= limit;
    }

    @Override
    public long remaining(String key, int limit, Duration window) {
        String value = redis.opsForValue().get("nexus:ratelimit:" + key);
        return Math.max(0, limit - (value == null ? 0 : Long.parseLong(value)));
    }

    @Override
    public void reset(String key) {
        redis.delete("nexus:ratelimit:" + key);
    }
}
