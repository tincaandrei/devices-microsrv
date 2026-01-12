package com.energy.monitoringservice.messaging;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SyncEventPayload {
    private String eventType;
    private String userId;
    private String firstName;
    private String lastName;
    private String email;
    private String deviceId;
    private String name;
    private BigDecimal maximumConsumption;
    private BigDecimal powerConsumption;
    private String ownerId;
}
