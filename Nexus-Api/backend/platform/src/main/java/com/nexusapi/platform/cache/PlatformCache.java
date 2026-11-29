package com.nexusapi.platform.cache;

import java.time.Duration;
import java.util.Optional;

public interface PlatformCache {
    void put(String key, Object value, Duration ttl);
    <T> Optional<T> get(String key, Class<T> type);
    void evict(String key);
    void evictPrefix(String prefix);
}
