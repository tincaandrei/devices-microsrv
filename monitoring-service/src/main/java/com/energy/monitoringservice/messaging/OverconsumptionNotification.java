package com.energy.monitoringservice.messaging;

import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OverconsumptionNotification {
    private String deviceId;
    private String deviceName;
    private String userId;
    private double measuredValue;
    private double threshold;
    private OffsetDateTime timestamp;
    private String message;
}
