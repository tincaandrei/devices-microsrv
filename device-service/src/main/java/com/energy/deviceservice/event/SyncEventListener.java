package com.energy.deviceservice.event;

import com.energy.deviceservice.service.UserSyncService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SyncEventListener {

    private final UserSyncService userSyncService;

    @RabbitListener(queues = "${messaging.sync-queue:sync.events.device-service}")
    public void handleSyncEvent(SyncEventPayload payload) {
        if ("USER_CREATED".equalsIgnoreCase(payload.getEventType()) && payload.getUserId() != null) {
            try {
                UUID userId = UUID.fromString(payload.getUserId());
                userSyncService.upsertUser(userId, payload.getFirstName(), payload.getLastName(), payload.getEmail());
            } catch (IllegalArgumentException ex) {
                log.warn("Discarding USER_CREATED event with invalid userId: {}", payload.getUserId());
            }
        }
    }
}
