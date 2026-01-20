package com.energy.websocketservice.controller;

import com.energy.websocketservice.dto.OverconsumptionNotification;
import com.energy.websocketservice.dto.TestNotificationRequest;
import com.energy.websocketservice.messaging.NotificationBroadcaster;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationBroadcaster broadcaster;

    @PostMapping("/test")
    public ResponseEntity<OverconsumptionNotification> sendTest(@Valid @RequestBody TestNotificationRequest request) {
        OverconsumptionNotification notification = OverconsumptionNotification.builder()
                .deviceId(request.getDeviceId())
                .deviceName(request.getDeviceName())
                .userId(request.getUserId())
                .measuredValue(request.getMeasuredValue())
                .threshold(request.getThreshold())
                .timestamp(request.getTimestamp() != null ? request.getTimestamp() : OffsetDateTime.now())
                .message(request.getMessage() != null ? request.getMessage() : "Test overconsumption alert")
                .build();

        broadcaster.broadcast(notification);
        return ResponseEntity.accepted().body(notification);
    }
}
