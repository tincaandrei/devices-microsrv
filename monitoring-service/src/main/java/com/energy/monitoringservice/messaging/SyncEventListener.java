package com.energy.monitoringservice.messaging;

import com.energy.monitoringservice.service.DeviceSyncService;
import com.energy.monitoringservice.service.UserSyncService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
@Slf4j
public class SyncEventListener {

    private final DeviceSyncService deviceSyncService;
    private final UserSyncService userSyncService;

    @RabbitListener(queues = "${messaging.sync-queue:sync.events.monitoring-service}")
    public void handleSync(SyncEventPayload payload) {
        if (payload == null || !StringUtils.hasText(payload.getEventType())) {
            return;
        }
        if ("USER_CREATED".equalsIgnoreCase(payload.getEventType()) && StringUtils.hasText(payload.getUserId())) {
            try {
                UUID userId = UUID.fromString(payload.getUserId());
                userSyncService.upsertUser(userId, payload.getFirstName(), payload.getLastName(), payload.getEmail());
            } catch (IllegalArgumentException ex) {
                log.warn("Invalid user id on USER_CREATED event: {}", payload.getUserId());
            }
        }
        if ("DEVICE_CREATED".equalsIgnoreCase(payload.getEventType()) && StringUtils.hasText(payload.getDeviceId())) {
            try {
                UUID deviceId = UUID.fromString(payload.getDeviceId());
                deviceSyncService.upsertDevice(deviceId, payload.getName(), payload.getMaximumConsumption(), payload.getPowerConsumption());
            } catch (IllegalArgumentException ex) {
                log.warn("Invalid device id on DEVICE_CREATED event: {}", payload.getDeviceId());
            }
        }
        if ("DEVICE_ASSIGNED".equalsIgnoreCase(payload.getEventType()) && StringUtils.hasText(payload.getDeviceId())) {
            try {
                UUID deviceId = UUID.fromString(payload.getDeviceId());
                deviceSyncService.upsertDevice(deviceId, payload.getName(), payload.getMaximumConsumption(), payload.getPowerConsumption());
            } catch (IllegalArgumentException ex) {
                log.warn("Invalid device id on DEVICE_ASSIGNED event: {}", payload.getDeviceId());
            }
        }
    }
}
