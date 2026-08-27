package com.example.locallife.service;

import com.example.locallife.common.BusinessException;
import com.example.locallife.domain.VoucherOrder;
import com.example.locallife.mapper.VoucherOrderMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class OrderQueryService {
    private final VoucherOrderMapper orderMapper;

    public OrderQueryService(VoucherOrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }

    public VoucherOrder get(Long orderId, Long userId) {
        VoucherOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("ORDER_NOT_READY", "订单仍在排队或不存在", HttpStatus.NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException("ORDER_FORBIDDEN", "无权查看该订单", HttpStatus.FORBIDDEN);
        }
        return order;
    }
}

