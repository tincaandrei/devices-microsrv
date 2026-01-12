package com.energy.monitoringservice.messaging;

import com.energy.monitoringservice.service.DeviceSyncService;
import com.energy.monitoringservice.service.MeasurementAggregationService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeviceMeasurementListener {

    private final MeasurementAggregationService aggregationService;
    private final DeviceSyncService deviceSyncService;

    @RabbitListener(queues = "${messaging.measurements-queue:device.measurements}")
    public void handleMeasurement(DeviceMeasurementMessage message) {
        if (message == null || !StringUtils.hasText(message.getDeviceId()) || message.getTimestamp() == null) {
            return;
        }
        try {
            UUID deviceId = UUID.fromString(message.getDeviceId());
            deviceSyncService.ensureDeviceExists(deviceId);
            aggregationService.recordMeasurement(deviceId, message.getTimestamp(), message.getMeasurementValue());
        } catch (IllegalArgumentException ex) {
            log.warn("Discarding measurement with invalid deviceId: {}", message.getDeviceId());
        }
    }
}
