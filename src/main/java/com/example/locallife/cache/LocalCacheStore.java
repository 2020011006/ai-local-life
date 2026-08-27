package com.example.locallife.cache;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Profile("!prod")
public class LocalCacheStore implements CacheStore {
    private final ConcurrentHashMap<String, StoredValue> values = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, LockValue> locks = new ConcurrentHashMap<>();

    @Override
    public Optional<CacheEnvelope> get(String key) {
        StoredValue value = values.get(key);
        if (value == null) {
            return Optional.empty();
        }
        if (!value.physicalExpireAt().isAfter(Instant.now())) {
            values.remove(key, value);
            return Optional.empty();
        }
        return Optional.of(value.envelope());
    }

    @Override
    public void put(String key, CacheEnvelope value, Duration physicalTtl) {
        values.put(key, new StoredValue(value, Instant.now().plus(physicalTtl)));
    }

    @Override
    public void remove(String key) {
        values.remove(key);
    }

    @Override
    public boolean tryLock(String lockKey, String ownerToken, Duration ttl) {
        Instant now = Instant.now();
        locks.compute(lockKey, (ignored, existing) -> {
            if (existing == null || !existing.expireAt().isAfter(now)) {
                return new LockValue(ownerToken, now.plus(ttl));
            }
            return existing;
        });
        LockValue acquired = locks.get(lockKey);
        return acquired != null && acquired.ownerToken().equals(ownerToken);
    }

    @Override
    public void unlock(String lockKey, String ownerToken) {
        locks.computeIfPresent(lockKey,
                (ignored, existing) -> existing.ownerToken().equals(ownerToken) ? null : existing);
    }

    private record StoredValue(CacheEnvelope envelope, Instant physicalExpireAt) {
    }

    private record LockValue(String ownerToken, Instant expireAt) {
    }
}

