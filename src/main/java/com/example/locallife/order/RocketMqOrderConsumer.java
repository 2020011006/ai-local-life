package com.example.locallife.order;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
@RocketMQMessageListener(
        topic = "${app.seckill.topic}",
        consumerGroup = "${app.seckill.consumer-group}",
        selectorExpression = "CREATE")
public class RocketMqOrderConsumer implements RocketMQListener<String> {
    private final ObjectMapper objectMapper;
    private final OrderProcessor orderProcessor;

    public RocketMqOrderConsumer(ObjectMapper objectMapper, OrderProcessor orderProcessor) {
        this.objectMapper = objectMapper;
        this.orderProcessor = orderProcessor;
    }

    @Override
    public void onMessage(String message) {
        try {
            orderProcessor.process(objectMapper.readValue(message, OrderCommand.class));
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Invalid order message", exception);
        }
    }
}

