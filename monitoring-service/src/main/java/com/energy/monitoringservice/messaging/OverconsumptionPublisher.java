package com.energy.monitoringservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OverconsumptionPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${messaging.overconsumption-queue:overconsumption.notifications}")
    private String overconsumptionQueueName;

    public void publish(OverconsumptionNotification notification) {
        try {
            rabbitTemplate.convertAndSend(overconsumptionQueueName, notification);
            log.info("Published overconsumption notification for device {}", notification.getDeviceId());
        } catch (Exception ex) {
            log.warn("Failed to publish overconsumption notification: {}", ex.getMessage());
        }
    }
}
