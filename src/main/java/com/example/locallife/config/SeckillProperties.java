package com.example.locallife.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.seckill")
public class SeckillProperties {
    private String topic = "local-life-seckill-order";
    private String consumerGroup = "local-life-order-consumer";

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getConsumerGroup() { return consumerGroup; }
    public void setConsumerGroup(String consumerGroup) { this.consumerGroup = consumerGroup; }
}

