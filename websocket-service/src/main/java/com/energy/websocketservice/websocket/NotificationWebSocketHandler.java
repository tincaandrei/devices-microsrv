package com.energy.websocketservice.websocket;

import com.energy.websocketservice.messaging.NotificationBroadcaster;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationWebSocketHandler extends TextWebSocketHandler {

    private final NotificationBroadcaster broadcaster;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        broadcaster.register(session);
        try {
            session.sendMessage(new TextMessage("{\"type\":\"WELCOME\",\"message\":\"Subscribed to overconsumption notifications\"}"));
        } catch (Exception ex) {
            log.warn("Failed to send welcome message to client: {}", ex.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        broadcaster.unregister(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // Optional hook: acknowledge pings to keep the socket active.
        try {
            session.sendMessage(new TextMessage("{\"type\":\"ACK\",\"message\":\"received\"}"));
        } catch (Exception ex) {
            log.warn("Failed to handle client message: {}", ex.getMessage());
        }
    }
}
