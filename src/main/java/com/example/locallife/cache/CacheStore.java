package com.example.locallife.cache;

import java.time.Duration;
import java.util.Optional;

public interface CacheStore {
    Optional<CacheEnvelope> get(String key);

    void put(String key, CacheEnvelope value, Duration physicalTtl);

    void remove(String key);

    boolean tryLock(String lockKey, String ownerToken, Duration ttl);

    void unlock(String lockKey, String ownerToken);
}

