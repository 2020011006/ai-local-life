package com.example.locallife.ai;

public interface CustomerSupportService {
    ChatReply chat(String conversationId, Long userId, String message);

    void clear(String conversationId, Long userId);
}
