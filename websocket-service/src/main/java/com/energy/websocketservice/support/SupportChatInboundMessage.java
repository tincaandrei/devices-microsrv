package com.energy.websocketservice.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupportChatInboundMessage {
    private String text;
    private String toUserId;
}
