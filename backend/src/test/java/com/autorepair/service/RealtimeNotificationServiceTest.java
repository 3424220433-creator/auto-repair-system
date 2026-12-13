package com.autorepair.service;

import com.autorepair.entity.Role;
import com.autorepair.entity.User;
import com.autorepair.security.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RealtimeNotificationServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void registersDeduplicatesMultiTargetAndRemovesBrokenSessions() throws Exception {
        RealtimeNotificationService service = new RealtimeNotificationService(objectMapper);

        WebSocketSession ownerSession = mockSession("s-owner", true);
        WebSocketSession inspectorSession = mockSession("s-insp", true);
        WebSocketSession brokenSession = mockSession("s-broken", true);

        service.register(ownerSession, loginUser(2L, List.of("OWNER")));
        service.register(inspectorSession, loginUser(6L, List.of("INSPECTOR")));
        service.register(brokenSession, loginUser(9L, List.of("ADVISOR")));
        assertThat(service.activeSessionCount()).isEqualTo(3);

        // User #2 matches both userId=2 and role="OWNER" -> should receive only 1 event (+ 1 CONNECTED)
        service.notifyOrderEvent(List.of(2L), List.of("OWNER"), "WORK_ORDER_EVENT",
                "待确认报价", "请确认报价", 10L, "WO-10", "QUOTE_PENDING");
        verify(ownerSession, times(2)).sendMessage(any(TextMessage.class));
        verify(inspectorSession, times(1)).sendMessage(any(TextMessage.class));

        // Simulate transport error on brokenSession when pushing to ADVISOR
        doThrow(new IOException("socket closed")).when(brokenSession).sendMessage(any(TextMessage.class));
        service.notifyOrderEvent(null, List.of("ADVISOR"), "WORK_ORDER_EVENT",
                "质检完成", "等待交车", 10L, "WO-10", "PENDING_DELIVERY");
        assertThat(service.activeSessionCount()).isEqualTo(2);

        service.unregister(ownerSession);
        service.unregister(inspectorSession);
        assertThat(service.activeSessionCount()).isZero();
    }

    private WebSocketSession mockSession(String id, boolean open) {
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn(id);
        when(session.isOpen()).thenReturn(open);
        return session;
    }

    private LoginUser loginUser(Long id, List<String> roleCodes) {
        User user = new User();
        user.setId(id);
        user.setUsername("u" + id);
        user.setPasswordHash("x");
        user.setEnabled(true);
        user.setTokenVersion(0);
        List<Role> roles = roleCodes.stream().map(code -> {
            Role role = new Role();
            role.setCode(code);
            return role;
        }).toList();
        return new LoginUser(user, roles, List.of());
    }
}
