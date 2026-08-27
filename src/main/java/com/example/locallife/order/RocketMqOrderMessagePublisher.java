package com.example.locallife.order;

import com.example.locallife.config.SeckillProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
public class RocketMqOrderMessagePublisher implements OrderMessagePublisher {
    private final RocketMQTemplate rocketMQTemplate;
    private final ObjectMapper objectMapper;
    private final SeckillProperties properties;

    public RocketMqOrderMessagePublisher(RocketMQTemplate rocketMQTemplate,
                                         ObjectMapper objectMapper,
                                         SeckillProperties properties) {
        this.rocketMQTemplate = rocketMQTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    public void publish(OrderCommand command) {
        try {
            rocketMQTemplate.syncSend(properties.getTopic() + ":CREATE", objectMapper.writeValueAsString(command));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize order command", exception);
        }
    }
}

