package com.example.locallife.controller;

import com.example.locallife.common.ApiResponse;
import com.example.locallife.domain.SeckillVoucher;
import com.example.locallife.dto.SeckillAcceptedResponse;
import com.example.locallife.dto.VoucherCreateRequest;
import com.example.locallife.service.SeckillService;
import com.example.locallife.service.VoucherService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/vouchers")
public class VoucherController {
    private final VoucherService voucherService;
    private final SeckillService seckillService;

    public VoucherController(VoucherService voucherService, SeckillService seckillService) {
        this.voucherService = voucherService;
        this.seckillService = seckillService;
    }

    @GetMapping
    ApiResponse<List<SeckillVoucher>> list(@RequestParam(required = false) @Positive Long merchantId) {
        return ApiResponse.ok(voucherService.list(merchantId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<SeckillVoucher> create(@Valid @RequestBody VoucherCreateRequest request) {
        return ApiResponse.ok(voucherService.create(request));
    }

    @PostMapping("/{voucherId}/seckill")
    @ResponseStatus(HttpStatus.ACCEPTED)
    ApiResponse<SeckillAcceptedResponse> seckill(
            @PathVariable @Positive Long voucherId,
            @RequestHeader("X-User-Id") @Positive Long userId) {
        return ApiResponse.accepted(seckillService.placeOrder(voucherId, userId));
    }
}

