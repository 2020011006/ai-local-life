package com.example.locallife.order;

import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class OrderIdGenerator {
    private static final long EPOCH_SECONDS = 1_735_689_600L; // 2025-01-01T00:00:00Z
    private static final long SEQUENCE_MASK = (1L << 20) - 1;
    private long lastSecond = -1;
    private long sequence = 0;

    public synchronized long nextId() {
        long second = Instant.now().getEpochSecond() - EPOCH_SECONDS;
        if (second < lastSecond) {
            throw new IllegalStateException("System clock moved backwards");
        }
        if (second == lastSecond) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                do {
                    second = Instant.now().getEpochSecond() - EPOCH_SECONDS;
                } while (second <= lastSecond);
            }
        } else {
            sequence = 0;
        }
        lastSecond = second;
        return (second << 20) | sequence;
    }
}

