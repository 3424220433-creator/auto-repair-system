package com.autorepair.service;

import com.autorepair.security.LoginUser;
import com.autorepair.vo.RealtimeNoticeMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks authenticated WebSocket sessions and pushes real-time notifications by user ID and role.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RealtimeNotificationService {
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, RegisteredSession> sessions = new ConcurrentHashMap<>();

    public void register(WebSocketSession session, LoginUser loginUser) {
        Set<String> roles = loginUser.getRoles() == null
                ? Set.of()
                : Set.copyOf(loginUser.getRoles());
        RegisteredSession registered = new RegisteredSession(session, loginUser.getUserId(), roles);
        sessions.put(session.getId(), registered);
        sendToSession(session, new RealtimeNoticeMessage(
                "CONNECTED",
                "实时通知已连接",
                "已开启工单与维修状态实时提醒",
                null,
                null,
                null,
                Instant.now()
        ));
    }

    public void unregister(WebSocketSession session) {
        if (session != null) {
            sessions.remove(session.getId());
        }
    }

    public int activeSessionCount() {
        return sessions.size();
    }

    public void notifyOrderEvent(Collection<Long> userIds, Collection<String> roleCodes,
                                 String type, String title, String content,
                                 Long orderId, String orderNo, String status) {
        RealtimeNoticeMessage payload = new RealtimeNoticeMessage(
                type,
                title,
                content,
                orderId,
                orderNo,
                status,
                Instant.now()
        );
        notifyTargets(userIds, roleCodes, payload);
    }

    public void notifyTargets(Collection<Long> userIds, Collection<String> roleCodes, RealtimeNoticeMessage message) {
        if (sessions.isEmpty()) {
            return;
        }
        Set<Long> targetUsers = userIds == null
                ? Set.of()
                : userIds.stream().filter(Objects::nonNull).collect(HashSet::new, HashSet::add, HashSet::addAll);
        Set<String> targetRoles = roleCodes == null
                ? Set.of()
                : roleCodes.stream().filter(Objects::nonNull).collect(HashSet::new, HashSet::add, HashSet::addAll);

        for (Map.Entry<String, RegisteredSession> entry : sessions.entrySet()) {
            RegisteredSession candidate = entry.getValue();
            if (!candidate.session().isOpen()) {
                sessions.remove(entry.getKey(), candidate);
                continue;
            }
            if (matches(candidate, targetUsers, targetRoles)) {
                sendToSession(candidate.session(), message);
            }
        }
    }

    private boolean matches(RegisteredSession candidate, Set<Long> targetUsers, Set<String> targetRoles) {
        if (targetUsers.contains(candidate.userId())) {
            return true;
        }
        for (String role : targetRoles) {
            if (candidate.roleCodes().contains(role)) {
                return true;
            }
        }
        return false;
    }

    private void sendToSession(WebSocketSession session, RealtimeNoticeMessage message) {
        try {
            String json = objectMapper.writeValueAsString(message);
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(json));
                }
            }
        } catch (IOException | RuntimeException ex) {
            log.debug("Failed to push WebSocket notification to session {}: {}", session.getId(), ex.getMessage());
            sessions.remove(session.getId());
        }
    }

    private record RegisteredSession(WebSocketSession session, Long userId, Set<String> roleCodes) {
    }
}
