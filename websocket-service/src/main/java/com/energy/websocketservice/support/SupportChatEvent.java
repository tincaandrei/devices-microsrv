package com.energy.websocketservice.support;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportChatEvent {
    private String type;
    private String text;
    private String fromUserId;
    private String fromUsername;
    private String fromRole;
    private String toUserId;
    private String sentAt;
    private List<SupportChatUser> users;
}
