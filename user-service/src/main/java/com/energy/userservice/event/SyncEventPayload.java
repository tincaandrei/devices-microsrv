package com.energy.userservice.event;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class SyncEventPayload {
    String eventType;
    String userId;
    String firstName;
    String lastName;
    String email;
}
