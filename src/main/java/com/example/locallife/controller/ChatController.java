package com.example.locallife.controller;

import com.example.locallife.ai.ChatReply;
import com.example.locallife.ai.CustomerSupportService;
import com.example.locallife.common.ApiResponse;
import com.example.locallife.dto.ChatRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {
    private final CustomerSupportService customerSupportService;

    public ChatController(CustomerSupportService customerSupportService) {
        this.customerSupportService = customerSupportService;
    }

    @PostMapping
    ApiResponse<ChatReply> chat(@RequestHeader("X-User-Id") @Positive Long userId,
                                @Valid @RequestBody ChatRequest request) {
        return ApiResponse.ok(customerSupportService.chat(
                request.conversationId(), userId, request.message()));
    }

    @DeleteMapping("/{conversationId}")
    ApiResponse<Void> clear(@PathVariable @NotBlank String conversationId,
                            @RequestHeader("X-User-Id") @Positive Long userId) {
        customerSupportService.clear(conversationId, userId);
        return ApiResponse.ok(null);
    }
}
