package com.autorepair.websocket;

import com.autorepair.security.LoginUser;
import com.autorepair.service.RealtimeNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
@RequiredArgsConstructor
public class NotificationWebSocketHandler extends TextWebSocketHandler {
    private final RealtimeNotificationService realtimeNotificationService;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Object attr = session.getAttributes().get(WebSocketAuthInterceptor.LOGIN_USER_ATTR);
        if (!(attr instanceof LoginUser loginUser)) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        realtimeNotificationService.register(session, loginUser);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        if ("PING".equalsIgnoreCase(message.getPayload())) {
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage("PONG"));
                }
            }
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        realtimeNotificationService.unregister(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        realtimeNotificationService.unregister(session);
    }
}
