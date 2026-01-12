package com.energy.deviceservice.event;

import com.energy.deviceservice.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SyncEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final RabbitConfig rabbitConfig;

    public void publishDeviceCreated(SyncEventPayload payload) {
        rabbitTemplate.convertAndSend(rabbitConfig.getSyncExchangeName(), "", payload);
    }

    public void publishDeviceAssigned(SyncEventPayload payload) {
        rabbitTemplate.convertAndSend(rabbitConfig.getSyncExchangeName(), "", payload);
    }

    public void publishDeviceUnassigned(SyncEventPayload payload) {
        rabbitTemplate.convertAndSend(rabbitConfig.getSyncExchangeName(), "", payload);
    }
}
