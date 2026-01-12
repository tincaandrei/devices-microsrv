package com.energy.devicesimulator.model;

import java.time.OffsetDateTime;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class MeasurementPayload {
    OffsetDateTime timestamp;
    String deviceId;
    double measurementValue;
}
