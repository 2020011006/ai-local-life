package com.example.locallife.seckill;

import com.example.locallife.domain.SeckillVoucher;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class LocalSeckillQualificationGateTest {

    @Test
    void atomicallyPreventsOversellingAndDuplicateOrders() throws Exception {
        LocalSeckillQualificationGate gate = new LocalSeckillQualificationGate();
        gate.initialize(voucher(1L, 20));

        int attempts = 200;
        ExecutorService executor = Executors.newFixedThreadPool(24);
        int concurrentWorkers = 24;
        CountDownLatch ready = new CountDownLatch(concurrentWorkers);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch finished = new CountDownLatch(attempts);
        AtomicInteger successes = new AtomicInteger();
        List<ReservationStatus> statuses = new ArrayList<>();

        for (int i = 0; i < attempts; i++) {
            long userId = i % 50L;
            executor.execute(() -> {
                if (ready.getCount() > 0) {
                    ready.countDown();
                }
                try {
                    start.await();
                    ReservationStatus result = gate.reserve(1L, userId, Instant.now());
                    synchronized (statuses) {
                        statuses.add(result);
                    }
                    if (result == ReservationStatus.SUCCESS) {
                        successes.incrementAndGet();
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } finally {
                    finished.countDown();
                }
            });
        }

        assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        assertThat(finished.await(10, TimeUnit.SECONDS)).isTrue();
        executor.shutdownNow();

        assertThat(successes).hasValue(20);
        assertThat(gate.remainingStock(1L)).isZero();
        assertThat(statuses).contains(ReservationStatus.DUPLICATE_ORDER, ReservationStatus.SOLD_OUT);
    }

    @Test
    void rollbackRestoresStockAndUserQualification() {
        LocalSeckillQualificationGate gate = new LocalSeckillQualificationGate();
        gate.initialize(voucher(2L, 1));

        assertThat(gate.reserve(2L, 99L, Instant.now())).isEqualTo(ReservationStatus.SUCCESS);
        gate.rollback(2L, 99L);

        assertThat(gate.remainingStock(2L)).isOne();
        assertThat(gate.reserve(2L, 99L, Instant.now())).isEqualTo(ReservationStatus.SUCCESS);
    }

    private static SeckillVoucher voucher(long id, int stock) {
        SeckillVoucher voucher = new SeckillVoucher();
        voucher.setId(id);
        voucher.setStock(stock);
        voucher.setBeginTime(LocalDateTime.now().minusMinutes(1));
        voucher.setEndTime(LocalDateTime.now().plusMinutes(10));
        return voucher;
    }
}
