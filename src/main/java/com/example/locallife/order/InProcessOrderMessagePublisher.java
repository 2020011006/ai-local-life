package com.example.locallife.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;

@Component
@Profile("!prod")
public class InProcessOrderMessagePublisher implements OrderMessagePublisher {
    private static final Logger log = LoggerFactory.getLogger(InProcessOrderMessagePublisher.class);
    private final TaskExecutor orderExecutor;
    private final OrderProcessor orderProcessor;

    public InProcessOrderMessagePublisher(@Qualifier("orderExecutor") TaskExecutor orderExecutor,
                                          OrderProcessor orderProcessor) {
        this.orderExecutor = orderExecutor;
        this.orderProcessor = orderProcessor;
    }

    @Override
    public void publish(OrderCommand command) {
        orderExecutor.execute(() -> {
            try {
                orderProcessor.process(command);
            } catch (RuntimeException exception) {
                log.error("In-process order consumption failed for orderId={}", command.orderId(), exception);
            }
        });
    }
}

