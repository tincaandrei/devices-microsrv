package com.energy.deviceservice.event;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class SyncEventPayload {
    String eventType;
    String deviceId;
    String name;
    BigDecimal maximumConsumption;
    BigDecimal powerConsumption;
    String userId;
    String ownerId;
    String firstName;
    String lastName;
    String email;
}
