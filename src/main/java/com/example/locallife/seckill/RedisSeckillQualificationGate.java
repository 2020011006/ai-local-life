package com.example.locallife.seckill;

import com.example.locallife.domain.SeckillVoucher;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

@Component
@Profile("prod")
public class RedisSeckillQualificationGate implements SeckillQualificationGate {
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Shanghai");
    private static final DefaultRedisScript<Long> RESERVE_SCRIPT = script("scripts/seckill-reserve.lua");
    private static final DefaultRedisScript<Long> INITIALIZE_SCRIPT = script("scripts/seckill-initialize.lua");
    private static final DefaultRedisScript<Long> ROLLBACK_SCRIPT = script("scripts/seckill-rollback.lua");

    private final StringRedisTemplate redisTemplate;

    public RedisSeckillQualificationGate(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void initialize(SeckillVoucher voucher) {
        redisTemplate.execute(
                INITIALIZE_SCRIPT,
                List.of(voucherKey(voucher.getId())),
                String.valueOf(voucher.getStock()),
                String.valueOf(voucher.getBeginTime().atZone(ZONE_ID).toInstant().toEpochMilli()),
                String.valueOf(voucher.getEndTime().atZone(ZONE_ID).toInstant().toEpochMilli()));
    }

    @Override
    public ReservationStatus reserve(Long voucherId, Long userId, Instant now) {
        Long result = redisTemplate.execute(
                RESERVE_SCRIPT,
                List.of(voucherKey(voucherId), orderUsersKey(voucherId)),
                String.valueOf(userId),
                String.valueOf(now.toEpochMilli()));
        int code = result == null ? 3 : result.intValue();
        return switch (code) {
            case 0 -> ReservationStatus.SUCCESS;
            case 1 -> ReservationStatus.SOLD_OUT;
            case 2 -> ReservationStatus.DUPLICATE_ORDER;
            case 4 -> ReservationStatus.NOT_STARTED;
            case 5 -> ReservationStatus.ENDED;
            default -> ReservationStatus.VOUCHER_NOT_INITIALIZED;
        };
    }

    @Override
    public void rollback(Long voucherId, Long userId) {
        redisTemplate.execute(
                ROLLBACK_SCRIPT,
                List.of(voucherKey(voucherId), orderUsersKey(voucherId)),
                String.valueOf(userId));
    }

    private static String voucherKey(Long voucherId) {
        return "seckill:voucher:{" + voucherId + "}";
    }

    private static String orderUsersKey(Long voucherId) {
        return "seckill:users:{" + voucherId + "}";
    }

    private static DefaultRedisScript<Long> script(String location) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new org.springframework.core.io.ClassPathResource(location));
        script.setResultType(Long.class);
        return script;
    }
}

