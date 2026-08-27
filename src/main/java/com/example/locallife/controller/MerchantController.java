package com.example.locallife.controller;

import com.example.locallife.common.ApiResponse;
import com.example.locallife.domain.Merchant;
import com.example.locallife.dto.MerchantCreateRequest;
import com.example.locallife.dto.MerchantUpdateRequest;
import com.example.locallife.service.AdminAccessService;
import com.example.locallife.service.MerchantService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/api/v1/merchants")
public class MerchantController {
    private final MerchantService merchantService;
    private final AdminAccessService adminAccessService;

    public MerchantController(MerchantService merchantService, AdminAccessService adminAccessService) {
        this.merchantService = merchantService;
        this.adminAccessService = adminAccessService;
    }

    @GetMapping
    ApiResponse<List<Merchant>> list(@RequestParam(required = false) String category) {
        return ApiResponse.ok(merchantService.list(category));
    }

    @GetMapping("/{id}")
    ApiResponse<Merchant> get(@PathVariable @Positive Long id) {
        return ApiResponse.ok(merchantService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<Merchant> create(@RequestHeader(value = "X-Admin-Key", required = false) String adminKey,
                                 @Valid @RequestBody MerchantCreateRequest request) {
        adminAccessService.requireValidKey(adminKey);
        return ApiResponse.ok(merchantService.create(request));
    }

    @PutMapping("/{id}")
    ApiResponse<Merchant> update(@PathVariable @Positive Long id,
                                 @RequestHeader(value = "X-Admin-Key", required = false) String adminKey,
                                 @Valid @RequestBody MerchantUpdateRequest request) {
        adminAccessService.requireValidKey(adminKey);
        return ApiResponse.ok(merchantService.update(id, request));
    }
}
