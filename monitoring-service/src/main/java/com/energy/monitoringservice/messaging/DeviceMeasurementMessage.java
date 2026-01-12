package com.energy.monitoringservice.messaging;

import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DeviceMeasurementMessage {
    private OffsetDateTime timestamp;
    private String deviceId;
    private double measurementValue;
}
