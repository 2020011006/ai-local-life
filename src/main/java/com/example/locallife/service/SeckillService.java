package com.example.locallife.service;

import com.example.locallife.common.BusinessException;
import com.example.locallife.dto.SeckillAcceptedResponse;
import com.example.locallife.order.OrderCommand;
import com.example.locallife.order.OrderIdGenerator;
import com.example.locallife.order.OrderMessagePublisher;
import com.example.locallife.seckill.ReservationStatus;
import com.example.locallife.seckill.SeckillQualificationGate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class SeckillService {
    private final SeckillQualificationGate qualificationGate;
    private final OrderMessagePublisher publisher;
    private final OrderIdGenerator idGenerator;

    public SeckillService(SeckillQualificationGate qualificationGate,
                          OrderMessagePublisher publisher,
                          OrderIdGenerator idGenerator) {
        this.qualificationGate = qualificationGate;
        this.publisher = publisher;
        this.idGenerator = idGenerator;
    }

    public SeckillAcceptedResponse placeOrder(Long voucherId, Long userId) {
        Instant now = Instant.now();
        ReservationStatus status = qualificationGate.reserve(voucherId, userId, now);
        if (status != ReservationStatus.SUCCESS) {
            throw error(status);
        }

        long orderId = idGenerator.nextId();
        try {
            publisher.publish(new OrderCommand(orderId, voucherId, userId, now));
        } catch (RuntimeException exception) {
            qualificationGate.rollback(voucherId, userId);
            throw new BusinessException("MESSAGE_PUBLISH_FAILED", "订单排队失败，请稍后重试", HttpStatus.SERVICE_UNAVAILABLE);
        }
        return new SeckillAcceptedResponse(orderId, "QUEUED", "/api/v1/orders/" + orderId);
    }

    private BusinessException error(ReservationStatus status) {
        return switch (status) {
            case SOLD_OUT -> new BusinessException("VOUCHER_SOLD_OUT", "优惠券已抢完", HttpStatus.CONFLICT);
            case DUPLICATE_ORDER -> new BusinessException("DUPLICATE_ORDER", "每位用户限购一单", HttpStatus.CONFLICT);
            case NOT_STARTED -> new BusinessException("SECKILL_NOT_STARTED", "秒杀尚未开始", HttpStatus.CONFLICT);
            case ENDED -> new BusinessException("SECKILL_ENDED", "秒杀已经结束", HttpStatus.CONFLICT);
            default -> new BusinessException("VOUCHER_NOT_FOUND", "秒杀券不存在或尚未初始化", HttpStatus.NOT_FOUND);
        };
    }
}

