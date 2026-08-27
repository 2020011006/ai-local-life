package com.example.locallife.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("app.ai")
public class AiProperties {
    private String apiKey = "";
    private String modelName = "qwen-plus";
    private Duration memoryTtl = Duration.ofHours(24);
    private int maxMessages = 20;

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public Duration getMemoryTtl() { return memoryTtl; }
    public void setMemoryTtl(Duration memoryTtl) { this.memoryTtl = memoryTtl; }
    public int getMaxMessages() { return maxMessages; }
    public void setMaxMessages(int maxMessages) { this.maxMessages = maxMessages; }
}

