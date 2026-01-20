package com.energy.websocketservice.messaging;

import com.energy.websocketservice.dto.OverconsumptionNotification;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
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
public class NotificationBroadcaster {

    private final ObjectMapper objectMapper;
    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

    public void register(WebSocketSession session) {
        sessions.add(session);
        log.info("Client connected to notifications ({} active)", sessions.size());
    }

    public void unregister(WebSocketSession session) {
        sessions.remove(session);
        log.info("Client disconnected from notifications ({} active)", sessions.size());
    }

    public void broadcast(OverconsumptionNotification notification) {
        if (notification == null) {
            return;
        }
        String payload;
        try {
            payload = objectMapper.writeValueAsString(notification);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize notification", e);
            return;
        }

        TextMessage message = new TextMessage(payload);
        sessions.forEach(session -> {
            if (session.isOpen()) {
                try {
                    session.sendMessage(message);
                } catch (IOException e) {
                    log.warn("Failed to deliver notification to client: {}", e.getMessage());
                }
            }
        });
    }
}
