package com.example.locallife.config;

import com.example.locallife.ai.MerchantAssistant;
import com.example.locallife.ai.MerchantTools;
import com.example.locallife.ai.RedisChatMemoryStore;
import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.util.StringUtils;

@Configuration
@Profile("prod")
public class LangChain4jConfig {

    @Bean
    ChatModel qwenChatModel(AiProperties properties) {
        if (!StringUtils.hasText(properties.getApiKey())) {
            throw new IllegalStateException("DASHSCOPE_API_KEY is required when the prod profile is active");
        }
        return QwenChatModel.builder()
                .apiKey(properties.getApiKey())
                .modelName(properties.getModelName())
                .temperature(0.3f)
                .build();
    }

    @Bean
    ChatMemoryProvider chatMemoryProvider(RedisChatMemoryStore memoryStore, AiProperties properties) {
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(properties.getMaxMessages())
                .chatMemoryStore(memoryStore)
                .build();
    }

    @Bean
    MerchantAssistant merchantAssistant(ChatModel qwenChatModel,
                                         ChatMemoryProvider chatMemoryProvider,
                                         MerchantTools merchantTools) {
        return AiServices.builder(MerchantAssistant.class)
                .chatModel(qwenChatModel)
                .chatMemoryProvider(chatMemoryProvider)
                .tools(merchantTools)
                .build();
    }
}

