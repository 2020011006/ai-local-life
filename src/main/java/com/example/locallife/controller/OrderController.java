package com.example.locallife.controller;

import com.example.locallife.common.ApiResponse;
import com.example.locallife.domain.VoucherOrder;
import com.example.locallife.service.OrderQueryService;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderQueryService orderQueryService;

    public OrderController(OrderQueryService orderQueryService) {
        this.orderQueryService = orderQueryService;
    }

    @GetMapping("/{orderId}")
    ApiResponse<VoucherOrder> get(@PathVariable @Positive Long orderId,
                                  @RequestHeader("X-User-Id") @Positive Long userId) {
        return ApiResponse.ok(orderQueryService.get(orderId, userId));
    }
}
