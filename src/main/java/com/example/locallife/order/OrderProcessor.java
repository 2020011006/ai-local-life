package com.example.locallife.order;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.locallife.domain.VoucherOrder;
import com.example.locallife.mapper.SeckillVoucherMapper;
import com.example.locallife.mapper.VoucherOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class OrderProcessor {
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Shanghai");
    private final VoucherOrderMapper orderMapper;
    private final SeckillVoucherMapper voucherMapper;

    public OrderProcessor(VoucherOrderMapper orderMapper, SeckillVoucherMapper voucherMapper) {
        this.orderMapper = orderMapper;
        this.voucherMapper = voucherMapper;
    }

    @Transactional
    public void process(OrderCommand command) {
        if (orderMapper.selectById(command.orderId()) != null) {
            return;
        }
        Long existing = orderMapper.selectCount(new LambdaQueryWrapper<VoucherOrder>()
                .eq(VoucherOrder::getUserId, command.userId())
                .eq(VoucherOrder::getVoucherId, command.voucherId()));
        if (existing > 0) {
            return;
        }
        if (voucherMapper.deductStock(command.voucherId()) != 1) {
            throw new IllegalStateException("Database stock is insufficient for voucher " + command.voucherId());
        }
        VoucherOrder order = new VoucherOrder();
        order.setId(command.orderId());
        order.setVoucherId(command.voucherId());
        order.setUserId(command.userId());
        order.setStatus("CREATED");
        order.setCreatedAt(LocalDateTime.ofInstant(command.requestedAt(), ZONE_ID));
        orderMapper.insert(order);
    }
}

