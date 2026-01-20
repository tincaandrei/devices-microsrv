package com.energy.monitoringservice.messaging;

import com.energy.monitoringservice.service.DeviceSyncService;
import com.energy.monitoringservice.service.MeasurementAggregationService;
import java.util.UUID;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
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
    private final OverconsumptionPublisher overconsumptionPublisher;

    @RabbitListener(queues = "${messaging.measurements-queue:device.measurements}")
    public void handleMeasurement(DeviceMeasurementMessage message) {
        if (message == null || !StringUtils.hasText(message.getDeviceId()) || message.getTimestamp() == null) {
            log.warn("Discarding measurement: missing deviceId or timestamp. Payload={}", message);
            return;
        }
        try {
            UUID deviceId = UUID.fromString(message.getDeviceId());
            var device = deviceSyncService.ensureDeviceExists(deviceId);
            double aggregatedKwh = aggregationService.recordMeasurement(deviceId, message.getTimestamp(), message.getMeasurementValue());
            log.info("Recorded measurement device={} value={}kWh hourTotal={}kWh maxConsumption={}",
                    deviceId,
                    message.getMeasurementValue(),
                    aggregatedKwh,
                    device.getMaximumConsumption());
            checkAndNotifyOverconsumption(
                    device.getId(),
                    device.getName(),
                    device.getMaximumConsumption(),
                    message.getTimestamp(),
                    aggregatedKwh);
        } catch (IllegalArgumentException ex) {
            log.warn("Discarding measurement with invalid deviceId: {}", message.getDeviceId());
        }
    }

    private void checkAndNotifyOverconsumption(UUID deviceId, String deviceName, BigDecimal threshold, OffsetDateTime timestamp, double aggregatedKwh) {
        if (threshold == null || threshold.doubleValue() <= 0) {
            log.info("Skipping overconsumption check for device {} because no maximumConsumption is set", deviceId);
            return;
        }

        double limit = threshold.doubleValue();
        OffsetDateTime effectiveTimestamp = timestamp != null ? timestamp : OffsetDateTime.now();
        boolean exceeded = aggregatedKwh > limit;
        log.debug("Overconsumption check device={} limit={} hourTotal={} exceeded={}",
                deviceId,
                limit,
                aggregatedKwh,
                exceeded);

        if (exceeded) {
            OverconsumptionNotification notification = OverconsumptionNotification.builder()
                    .deviceId(deviceId.toString())
                    .deviceName(deviceName)
                    .measuredValue(aggregatedKwh)
                    .threshold(limit)
                    .timestamp(effectiveTimestamp)
                    .message("Overconsumption detected: " + aggregatedKwh + " kWh, limit " + limit + " kWh")
                    .build();
            log.info("Overconsumption detected for device {} [{}]: hourTotal={} threshold={}", deviceId, deviceName, aggregatedKwh, limit);
            overconsumptionPublisher.publish(notification);
        } else {
            log.debug("No overconsumption for device {} [{}]: hourTotal={} threshold={}", deviceId, deviceName, aggregatedKwh, limit);
        }
    }
}
