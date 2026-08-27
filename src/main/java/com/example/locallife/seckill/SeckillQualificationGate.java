package com.example.locallife.seckill;

import com.example.locallife.domain.SeckillVoucher;

import java.time.Instant;

public interface SeckillQualificationGate {
    void initialize(SeckillVoucher voucher);

    ReservationStatus reserve(Long voucherId, Long userId, Instant now);

    void rollback(Long voucherId, Long userId);
}

