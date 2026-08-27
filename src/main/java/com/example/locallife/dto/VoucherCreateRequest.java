package com.example.locallife.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VoucherCreateRequest(
        @NotNull @Positive Long merchantId,
        @NotBlank String title,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        @NotNull @Positive Integer stock,
        @NotNull LocalDateTime beginTime,
        @NotNull @Future LocalDateTime endTime) {
}

