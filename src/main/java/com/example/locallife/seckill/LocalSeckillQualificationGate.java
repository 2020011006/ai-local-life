package com.example.locallife.seckill;

import com.example.locallife.domain.SeckillVoucher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Profile("!prod")
public class LocalSeckillQualificationGate implements SeckillQualificationGate {
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Shanghai");
    private final ConcurrentHashMap<Long, VoucherState> vouchers = new ConcurrentHashMap<>();

    @Override
    public void initialize(SeckillVoucher voucher) {
        vouchers.putIfAbsent(voucher.getId(), new VoucherState(
                voucher.getStock(),
                voucher.getBeginTime().atZone(ZONE_ID).toInstant(),
                voucher.getEndTime().atZone(ZONE_ID).toInstant()));
    }

    @Override
    public ReservationStatus reserve(Long voucherId, Long userId, Instant now) {
        VoucherState state = vouchers.get(voucherId);
        if (state == null) {
            return ReservationStatus.VOUCHER_NOT_INITIALIZED;
        }
        synchronized (state) {
            if (now.isBefore(state.beginTime)) {
                return ReservationStatus.NOT_STARTED;
            }
            if (now.isAfter(state.endTime)) {
                return ReservationStatus.ENDED;
            }
            if (state.users.contains(userId)) {
                return ReservationStatus.DUPLICATE_ORDER;
            }
            if (state.stock <= 0) {
                return ReservationStatus.SOLD_OUT;
            }
            state.stock--;
            state.users.add(userId);
            return ReservationStatus.SUCCESS;
        }
    }

    @Override
    public void rollback(Long voucherId, Long userId) {
        VoucherState state = vouchers.get(voucherId);
        if (state == null) {
            return;
        }
        synchronized (state) {
            if (state.users.remove(userId)) {
                state.stock++;
            }
        }
    }

    int remainingStock(Long voucherId) {
        VoucherState state = vouchers.get(voucherId);
        if (state == null) {
            return -1;
        }
        synchronized (state) {
            return state.stock;
        }
    }

    private static final class VoucherState {
        private int stock;
        private final Instant beginTime;
        private final Instant endTime;
        private final Set<Long> users = new HashSet<>();

        private VoucherState(int stock, Instant beginTime, Instant endTime) {
            this.stock = stock;
            this.beginTime = beginTime;
            this.endTime = endTime;
        }
    }
}

