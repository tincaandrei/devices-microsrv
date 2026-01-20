package com.energy.websocketservice.support;

import lombok.Value;

@Value
public class SupportChatIdentity {
    String userId;
    String username;
    SupportRole role;
}
