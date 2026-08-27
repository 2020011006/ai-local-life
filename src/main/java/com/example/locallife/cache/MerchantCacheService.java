package com.example.locallife.cache;

import com.example.locallife.config.CacheProperties;
import com.example.locallife.domain.Merchant;
import com.example.locallife.mapper.MerchantMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

@Service
public class MerchantCacheService {
    private static final Logger log = LoggerFactory.getLogger(MerchantCacheService.class);
    private static final String KEY_PREFIX = "cache:merchant:";
    private static final String LOCK_PREFIX = "lock:cache:merchant:";

    private final MerchantMapper merchantMapper;
    private final CacheStore cacheStore;
    private final MerchantBloomFilter bloomFilter;
    private final ObjectMapper objectMapper;
    private final CacheProperties properties;
    private final TaskExecutor rebuildExecutor;
    private final Cache<String, CacheEnvelope> l1;

    public MerchantCacheService(MerchantMapper merchantMapper,
                                CacheStore cacheStore,
                                MerchantBloomFilter bloomFilter,
                                ObjectMapper objectMapper,
                                CacheProperties properties,
                                @Qualifier("cacheRebuildExecutor") TaskExecutor rebuildExecutor) {
        this.merchantMapper = merchantMapper;
        this.cacheStore = cacheStore;
        this.bloomFilter = bloomFilter;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.rebuildExecutor = rebuildExecutor;
        this.l1 = Caffeine.newBuilder()
                .maximumSize(properties.getMaximumSize())
                .expireAfterWrite(properties.getPhysicalTtl().toMillis(), TimeUnit.MILLISECONDS)
                .build();
    }

    public Optional<Merchant> findById(Long merchantId) {
        String key = KEY_PREFIX + merchantId;
        CacheEnvelope envelope = l1.getIfPresent(key);
        if (envelope == null) {
            envelope = cacheStore.get(key).orElse(null);
            if (envelope == null) {
                envelope = loadColdValue(merchantId, key);
            }
            if (envelope != null) {
                l1.put(key, envelope);
            }
        }

        if (envelope == null || envelope.nullValue()) {
            return Optional.empty();
        }
        Merchant merchant = deserialize(envelope.payload());
        if (envelope.logicallyExpired()) {
            rebuildInBackground(merchantId, key);
        }
        return Optional.of(merchant);
    }

    public void evict(Long merchantId) {
        String key = KEY_PREFIX + merchantId;
        l1.invalidate(key);
        cacheStore.remove(key);
    }

    private CacheEnvelope loadColdValue(Long merchantId, String key) {
        if (!bloomFilter.mightContain(merchantId)) {
            return writeNull(key);
        }

        String owner = UUID.randomUUID().toString();
        String lockKey = LOCK_PREFIX + merchantId;
        boolean locked = cacheStore.tryLock(lockKey, owner, Duration.ofSeconds(10));
        try {
            if (!locked) {
                LockSupport.parkNanos(Duration.ofMillis(20).toNanos());
                Optional<CacheEnvelope> concurrentValue = cacheStore.get(key);
                if (concurrentValue.isPresent()) {
                    return concurrentValue.get();
                }
            } else {
                Optional<CacheEnvelope> doubleChecked = cacheStore.get(key);
                if (doubleChecked.isPresent()) {
                    return doubleChecked.get();
                }
            }
            return loadAndWrite(merchantId, key);
        } finally {
            if (locked) {
                cacheStore.unlock(lockKey, owner);
            }
        }
    }

    private CacheEnvelope loadAndWrite(Long merchantId, String key) {
        Merchant merchant = merchantMapper.selectById(merchantId);
        if (merchant == null) {
            return writeNull(key);
        }
        CacheEnvelope envelope = new CacheEnvelope(
                serialize(merchant), false, Instant.now().plus(properties.getLogicalTtl()));
        cacheStore.put(key, envelope, properties.getPhysicalTtl());
        l1.put(key, envelope);
        return envelope;
    }

    private CacheEnvelope writeNull(String key) {
        CacheEnvelope envelope = new CacheEnvelope(null, true, Instant.now().plus(properties.getNullTtl()));
        cacheStore.put(key, envelope, properties.getNullTtl());
        l1.put(key, envelope);
        return envelope;
    }

    private void rebuildInBackground(Long merchantId, String key) {
        String lockKey = LOCK_PREFIX + merchantId;
        String owner = UUID.randomUUID().toString();
        if (!cacheStore.tryLock(lockKey, owner, Duration.ofSeconds(10))) {
            return;
        }
        rebuildExecutor.execute(() -> {
            try {
                loadAndWrite(merchantId, key);
            } catch (RuntimeException exception) {
                log.warn("Failed to rebuild merchant cache for id={}", merchantId, exception);
            } finally {
                cacheStore.unlock(lockKey, owner);
            }
        });
    }

    private String serialize(Merchant merchant) {
        try {
            return objectMapper.writeValueAsString(merchant);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize merchant", exception);
        }
    }

    private Merchant deserialize(String payload) {
        try {
            return objectMapper.readValue(payload, Merchant.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not deserialize merchant", exception);
        }
    }
}

