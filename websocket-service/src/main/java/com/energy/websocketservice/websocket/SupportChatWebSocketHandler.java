package com.energy.websocketservice.websocket;

import com.energy.websocketservice.support.AuthServiceClient;
import com.energy.websocketservice.support.SupportChatEvent;
import com.energy.websocketservice.support.SupportChatIdentity;
import com.energy.websocketservice.support.SupportChatInboundMessage;
import com.energy.websocketservice.support.SupportChatRegistry;
import com.energy.websocketservice.support.SupportChatUser;
import com.energy.websocketservice.support.SupportRole;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@RequiredArgsConstructor
@Slf4j
public class SupportChatWebSocketHandler extends TextWebSocketHandler {

    private static final String IDENTITY_KEY = "supportIdentity";

    private final AuthServiceClient authServiceClient;
    private final SupportChatRegistry registry;
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        SupportChatIdentity identity = resolveIdentity(session);
        if (identity == null) {
            closeUnauthorized(session);
            return;
        }
        session.getAttributes().put(IDENTITY_KEY, identity);
        if (identity.getRole() == SupportRole.ADMIN) {
            registry.registerAdmin(session);
            sendActiveUsers(session);
        } else {
            boolean firstConnection = registry.registerUser(identity, session);
            if (firstConnection) {
                notifyUserJoined(identity);
            }
        }
        sendWelcome(session, identity);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        SupportChatIdentity identity = getIdentity(session);
        if (identity == null) {
            return;
        }
        if (identity.getRole() == SupportRole.ADMIN) {
            registry.unregisterAdmin(session);
        } else {
            boolean removed = registry.unregisterUser(identity, session);
            if (removed) {
                notifyUserLeft(identity);
            }
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        SupportChatIdentity identity = getIdentity(session);
        if (identity == null) {
            closeUnauthorized(session);
            return;
        }
        SupportChatInboundMessage inbound = readInbound(message.getPayload());
        if (inbound == null || !StringUtils.hasText(inbound.getText())) {
            return;
        }
        SupportChatEvent event = SupportChatEvent.builder()
                .type("CHAT_MESSAGE")
                .text(inbound.getText().trim())
                .fromUserId(identity.getUserId())
                .fromUsername(identity.getUsername())
                .fromRole(identity.getRole().name())
                .sentAt(Instant.now().toString())
                .build();

        if (identity.getRole() == SupportRole.ADMIN) {
            if (!StringUtils.hasText(inbound.getToUserId())) {
                registry.sendToSession(session, SupportChatEvent.builder()
                        .type("ERROR")
                        .text("Select a user before replying.")
                        .sentAt(Instant.now().toString())
                        .build());
                return;
            }
            event.setToUserId(inbound.getToUserId());
            registry.sendToUser(inbound.getToUserId(), event);
            registry.sendToAdmin(session, event);
        } else {
            registry.sendToUser(identity.getUserId(), event);
            registry.sendToAdmins(event);
        }
    }

    private SupportChatIdentity resolveIdentity(WebSocketSession session) {
        String token = extractToken(session);
        if (!StringUtils.hasText(token)) {
            return null;
        }
        return authServiceClient.validateToken(token);
    }

    private SupportChatInboundMessage readInbound(String payload) {
        try {
            return objectMapper.readValue(payload, SupportChatInboundMessage.class);
        } catch (Exception ex) {
            log.warn("Failed to parse support chat payload: {}", ex.getMessage());
            return null;
        }
    }

    private String extractToken(WebSocketSession session) {
        HttpHeaders headers = session.getHandshakeHeaders();
        String authHeader = headers.getFirst(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(authHeader)) {
            return authHeader;
        }
        URI uri = session.getUri();
        if (uri == null) {
            return null;
        }
        return UriComponentsBuilder.fromUri(uri).build().getQueryParams().getFirst("token");
    }

    private SupportChatIdentity getIdentity(WebSocketSession session) {
        Object value = session.getAttributes().get(IDENTITY_KEY);
        return value instanceof SupportChatIdentity identity ? identity : null;
    }

    private void sendActiveUsers(WebSocketSession session) {
        List<SupportChatUser> users = registry.listActiveUsers();
        registry.sendToSession(session, SupportChatEvent.builder()
                .type("ACTIVE_USERS")
                .users(users)
                .sentAt(Instant.now().toString())
                .build());
    }

    private void notifyUserJoined(SupportChatIdentity identity) {
        registry.sendToAdmins(SupportChatEvent.builder()
                .type("USER_JOINED")
                .fromUserId(identity.getUserId())
                .fromUsername(identity.getUsername())
                .fromRole(identity.getRole().name())
                .sentAt(Instant.now().toString())
                .build());
    }

    private void notifyUserLeft(SupportChatIdentity identity) {
        registry.sendToAdmins(SupportChatEvent.builder()
                .type("USER_LEFT")
                .fromUserId(identity.getUserId())
                .fromUsername(identity.getUsername())
                .fromRole(identity.getRole().name())
                .sentAt(Instant.now().toString())
                .build());
    }

    private void sendWelcome(WebSocketSession session, SupportChatIdentity identity) {
        registry.sendToSession(session, SupportChatEvent.builder()
                .type("WELCOME")
                .text(identity.getRole() == SupportRole.ADMIN
                        ? "Connected to support admin chat."
                        : "Connected to support chat. An admin will reply shortly.")
                .sentAt(Instant.now().toString())
                .build());
    }

    private void closeUnauthorized(WebSocketSession session) {
        try {
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Unauthorized"));
        } catch (Exception ex) {
            log.warn("Failed to close unauthorized support chat session: {}", ex.getMessage());
        }
    }
}
