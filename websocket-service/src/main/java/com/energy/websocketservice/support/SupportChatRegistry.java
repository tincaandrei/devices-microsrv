package com.energy.websocketservice.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

@Component
@RequiredArgsConstructor
@Slf4j
public class SupportChatRegistry {

    private final ObjectMapper objectMapper;
    private final Map<String, Set<WebSocketSession>> userSessions = new ConcurrentHashMap<>();
    private final Map<String, SupportChatUser> activeUsers = new ConcurrentHashMap<>();
    private final Map<String, WebSocketSession> adminSessions = new ConcurrentHashMap<>();

    public boolean registerUser(SupportChatIdentity identity, WebSocketSession session) {
        activeUsers.putIfAbsent(identity.getUserId(), new SupportChatUser(identity.getUserId(), identity.getUsername()));
        Set<WebSocketSession> sessions = userSessions.computeIfAbsent(
                identity.getUserId(),
                key -> ConcurrentHashMap.newKeySet()
        );
        boolean isFirst = sessions.isEmpty();
        sessions.add(session);
        return isFirst;
    }

    public void registerAdmin(WebSocketSession session) {
        adminSessions.put(session.getId(), session);
    }

    public boolean unregisterUser(SupportChatIdentity identity, WebSocketSession session) {
        Set<WebSocketSession> sessions = userSessions.get(identity.getUserId());
        if (sessions == null) {
            return false;
        }
        sessions.remove(session);
        if (!sessions.isEmpty()) {
            return false;
        }
        userSessions.remove(identity.getUserId());
        activeUsers.remove(identity.getUserId());
        return true;
    }

    public void unregisterAdmin(WebSocketSession session) {
        adminSessions.remove(session.getId());
    }

    public List<SupportChatUser> listActiveUsers() {
        return new ArrayList<>(activeUsers.values());
    }

    public void sendToAdmins(SupportChatEvent event) {
        TextMessage message = serialize(event);
        if (message == null) {
            return;
        }
        adminSessions.values().forEach(session -> safeSend(session, message));
    }

    public void sendToSession(WebSocketSession session, SupportChatEvent event) {
        TextMessage message = serialize(event);
        if (message != null) {
            safeSend(session, message);
        }
    }

    public void sendToAdmin(WebSocketSession session, SupportChatEvent event) {
        sendToSession(session, event);
    }

    public void sendToUser(String userId, SupportChatEvent event) {
        Set<WebSocketSession> sessions = userSessions.get(userId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        TextMessage message = serialize(event);
        if (message == null) {
            return;
        }
        sessions.forEach(session -> safeSend(session, message));
    }

    private TextMessage serialize(SupportChatEvent event) {
        try {
            return new TextMessage(objectMapper.writeValueAsString(event));
        } catch (IOException ex) {
            log.warn("Failed to serialize support chat event: {}", ex.getMessage());
            return null;
        }
    }

    private void safeSend(WebSocketSession session, TextMessage message) {
        if (session == null || !session.isOpen()) {
            return;
        }
        try {
            session.sendMessage(message);
        } catch (IOException ex) {
            log.warn("Failed to send support chat message: {}", ex.getMessage());
        }
    }
}
