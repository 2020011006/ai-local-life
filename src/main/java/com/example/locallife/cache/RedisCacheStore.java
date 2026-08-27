package com.example.locallife.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.Optional;

@Component
@Profile("prod")
public class RedisCacheStore implements CacheStore {
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisCacheStore(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<CacheEnvelope> get(String key) {
        String json = redisTemplate.opsForValue().get(key);
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(json, CacheEnvelope.class));
        } catch (JsonProcessingException exception) {
            redisTemplate.delete(key);
            throw new IllegalStateException("Invalid cache value for " + key, exception);
        }
    }

    @Override
    public void put(String key, CacheEnvelope value, Duration physicalTtl) {
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value), physicalTtl);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize cache value", exception);
        }
    }

    @Override
    public void remove(String key) {
        redisTemplate.delete(key);
    }

    @Override
    public boolean tryLock(String lockKey, String ownerToken, Duration ttl) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(lockKey, ownerToken, ttl));
    }

    @Override
    public void unlock(String lockKey, String ownerToken) {
        redisTemplate.execute(UNLOCK_SCRIPT, Collections.singletonList(lockKey), ownerToken);
    }
}

