package com.example.locallife.cache;

import java.time.Instant;

public record CacheEnvelope(String payload, boolean nullValue, Instant logicalExpireAt) {
    public boolean logicallyExpired() {
        return logicalExpireAt != null && !logicalExpireAt.isAfter(Instant.now());
    }
}

