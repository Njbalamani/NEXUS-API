package com.nexusapi.platform.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ConditionalOnProperty(prefix = "nexus.infrastructure", name = "redis", havingValue = "false", matchIfMissing = true)
public class InMemoryPlatformCache implements PlatformCache {
    private record Entry(String json, long expiresAt) {}
    private final Map<String, Entry> store = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public InMemoryPlatformCache(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void put(String key, Object value, Duration ttl) {
        try {
            store.put(key, new Entry(objectMapper.writeValueAsString(value), System.currentTimeMillis() + ttl.toMillis()));
        } catch (Exception e) {
            throw new IllegalStateException("Unable to cache value", e);
        }
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> type) {
        Entry entry = store.get(key);
        if (entry == null || entry.expiresAt() < System.currentTimeMillis()) {
            store.remove(key);
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(entry.json(), type));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Override
    public void evict(String key) {
        store.remove(key);
    }

    @Override
    public void evictPrefix(String prefix) {
        store.keySet().removeIf(key -> key.startsWith(prefix));
    }
}
