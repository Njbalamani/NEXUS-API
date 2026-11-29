package com.nexusapi.platform.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

@Component
@ConditionalOnProperty(prefix = "nexus.infrastructure", name = "redis", havingValue = "true")
public class RedisPlatformCache implements PlatformCache {
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public RedisPlatformCache(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    @Override
    public void put(String key, Object value, Duration ttl) {
        try {
            redis.opsForValue().set("nexus:cache:" + key, objectMapper.writeValueAsString(value), ttl);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to cache value", e);
        }
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> type) {
        String value = redis.opsForValue().get("nexus:cache:" + key);
        if (value == null) return Optional.empty();
        try {
            return Optional.of(objectMapper.readValue(value, type));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Override
    public void evict(String key) {
        redis.delete("nexus:cache:" + key);
    }

    @Override
    public void evictPrefix(String prefix) {
        Set<String> keys = redis.keys("nexus:cache:" + prefix + "*");
        if (keys != null && !keys.isEmpty()) redis.delete(keys);
    }
}
