package com.example.locallife.order;

public interface OrderMessagePublisher {
    void publish(OrderCommand command);
}

