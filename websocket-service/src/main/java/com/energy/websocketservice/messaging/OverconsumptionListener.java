package com.energy.websocketservice.messaging;

import com.energy.websocketservice.dto.OverconsumptionNotification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
@Slf4j
public class OverconsumptionListener {

    private final NotificationBroadcaster broadcaster;

    @RabbitListener(
            queues = "${messaging.overconsumption-queue:overconsumption.notifications}",
            errorHandler = "overconsumptionListenerErrorHandler"
    )
    public void handleOverconsumption(OverconsumptionNotification notification) {
        if (notification == null || !StringUtils.hasText(notification.getDeviceId())) {
            log.warn("Ignored malformed overconsumption notification: {}", notification);
            return;
        }
        log.info("Broadcasting overconsumption event for device {}", notification.getDeviceId());
        broadcaster.broadcast(notification);
    }
}
