package com.energy.userservice.event;

import com.energy.userservice.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SyncEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final RabbitConfig rabbitConfig;

    public void publishUserCreated(SyncEventPayload payload) {
        rabbitTemplate.convertAndSend(rabbitConfig.getSyncExchangeName(), "", payload);
    }
}
