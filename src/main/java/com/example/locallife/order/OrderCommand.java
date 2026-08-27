package com.example.locallife.order;

import java.time.Instant;

public record OrderCommand(Long orderId, Long voucherId, Long userId, Instant requestedAt) {
}

