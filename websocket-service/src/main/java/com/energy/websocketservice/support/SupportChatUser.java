package com.energy.websocketservice.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupportChatUser {
    private String userId;
    private String username;
}
