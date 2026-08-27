package com.example.locallife.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MerchantUpdateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 50) String category,
        @NotBlank @Size(max = 255) String address,
        @Size(max = 30) String phone,
        @Size(max = 1000) String description,
        @Size(max = 500) String promotion,
        @Size(max = 100) String openHours) {
}

