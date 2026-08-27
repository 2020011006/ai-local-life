package com.example.locallife.ai;

import com.example.locallife.config.AiProperties;
import com.example.locallife.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@Profile("prod")
public class LangChainCustomerSupportService implements CustomerSupportService {
    private static final Logger log = LoggerFactory.getLogger(LangChainCustomerSupportService.class);
    private final MerchantAssistant assistant;
    private final RedisChatMemoryStore memoryStore;
    private final AiProperties properties;

    public LangChainCustomerSupportService(MerchantAssistant assistant,
                                           RedisChatMemoryStore memoryStore,
                                           AiProperties properties) {
        this.assistant = assistant;
        this.memoryStore = memoryStore;
        this.properties = properties;
    }

    @Override
    public ChatReply chat(String conversationId, Long userId, String message) {
        String scopedConversationId = userId + ":" + conversationId;
        try {
            String answer = assistant.chat(scopedConversationId, message);
            return new ChatReply(conversationId, answer, properties.getModelName(), "redis");
        } catch (RuntimeException exception) {
            log.warn("Qwen chat failed for userId={} conversationId={}", userId, conversationId, exception);
            throw new BusinessException(
                    "AI_SERVICE_UNAVAILABLE",
                    "AI 助手暂时开小差了，请稍后再试",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    @Override
    public void clear(String conversationId, Long userId) {
        memoryStore.deleteMessages(userId + ":" + conversationId);
    }
}
