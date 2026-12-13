package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import javax.sql.DataSource;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WebSocketIntegrationTest {
    private static final List<String> SEED_RESET_TABLES = List.of(
            "sys_audit_log", "work_order_attachment", "verification_code",
            "notification_mail", "work_order_log",
            "inventory_transaction", "quality_inspection",
            "settlement", "material_requisition_item", "material_requisition", "repair_item", "part",
            "repair_order", "appointment", "vehicle", "sys_role_permission", "sys_seed", "sys_user_role",
            "sys_permission", "sys_role", "sys_user"
    );

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @BeforeEach
    void resetDatabase() {
        SEED_RESET_TABLES.forEach(table -> jdbcTemplate.update("DELETE FROM " + table));
        jdbcTemplate.update("DELETE FROM sqlite_sequence");
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.setSqlScriptEncoding("UTF-8");
        populator.addScripts(new ClassPathResource("data.sql"));
        populator.execute(dataSource);
    }

    @Test
    void enforcesJwtAuthAtHandshakeAndPushesRealTimeQuoteEvents() throws Exception {
        StandardWebSocketClient client = new StandardWebSocketClient();
        String baseWsUrl = "ws://localhost:" + port + "/ws/notifications";

        // 1. Reject anonymous or invalid-token handshakes
        assertThatThrownBy(() -> client.execute(new TextWebSocketHandler(), baseWsUrl).get(3, TimeUnit.SECONDS))
                .isInstanceOf(Exception.class);
        assertThatThrownBy(() -> client.execute(new TextWebSocketHandler(), baseWsUrl + "?token=invalid.jwt.value")
                .get(3, TimeUnit.SECONDS))
                .isInstanceOf(Exception.class);

        // 2. Reject refresh token on WebSocket handshake
        JsonNode ownerLogin = login("owner", "Owner123");
        String ownerToken = ownerLogin.at("/data/token").asText();
        String ownerRefresh = ownerLogin.at("/data/refreshToken").asText();
        assertThatThrownBy(() -> client.execute(new TextWebSocketHandler(), baseWsUrl + "?token=" + ownerRefresh)
                .get(3, TimeUnit.SECONDS))
                .isInstanceOf(Exception.class);

        // 3. Connect authenticated owner session, verify CONNECTED + PING/PONG
        BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        WebSocketSession session = client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession ws, TextMessage message) {
                messages.offer(message.getPayload());
            }
        }, new WebSocketHttpHeaders(), URI.create(baseWsUrl + "?token=" + ownerToken)).get(5, TimeUnit.SECONDS);

        try {
            String connectedPayload = messages.poll(3, TimeUnit.SECONDS);
            assertThat(connectedPayload).isNotNull();
            assertThat(objectMapper.readTree(connectedPayload).path("type").asText()).isEqualTo("CONNECTED");

            session.sendMessage(new TextMessage("PING"));
            assertThat(messages.poll(3, TimeUnit.SECONDS)).isEqualTo("PONG");

            // 4. Advisor creates order, accepts reception, submits quote -> owner receives live push
            String advisorToken = login("advisor", "Advisor123").at("/data/token").asText();
            long orderId = callApi(HttpMethod.POST, "/api/work-orders", advisorToken,
                    Map.of("vehicleId", 1, "problemDescription", "异响排查", "technicianId", 4))
                    .at("/data/id").asLong();
            callApi(HttpMethod.POST, "/api/work-orders/" + orderId + "/reception", advisorToken, null);
            callApi(HttpMethod.POST, "/api/work-orders/" + orderId + "/quote", advisorToken, Map.of(
                    "inspectionResult", "需更换前刹车片",
                    "items", List.of(Map.of("itemName", "前刹车片更换", "description", "材料加人工", "quantity", 1, "unitPriceCents", 32000))
            ));

            String pushed = messages.poll(5, TimeUnit.SECONDS);
            assertThat(pushed).isNotNull();
            JsonNode notice = objectMapper.readTree(pushed);
            assertThat(notice.path("type").asText()).isEqualTo("WORK_ORDER_EVENT");
            assertThat(notice.path("status").asText()).isEqualTo("QUOTE_PENDING");
            assertThat(notice.path("orderId").asLong()).isEqualTo(orderId);
        } finally {
            if (session.isOpen()) {
                session.close();
            }
        }

        // 5. After owner logs out (tokenVersion incremented), old token can no longer open WebSocket
        callApi(HttpMethod.POST, "/api/auth/logout", ownerToken, null);
        assertThatThrownBy(() -> client.execute(new TextWebSocketHandler(), baseWsUrl + "?token=" + ownerToken)
                .get(3, TimeUnit.SECONDS))
                .isInstanceOf(Exception.class);
    }

    private JsonNode login(String username, String password) throws Exception {
        return callApi(HttpMethod.POST, "/api/auth/login", null, Map.of("username", username, "password", password));
    }

    private JsonNode callApi(HttpMethod method, String path, String bearerToken, Object body) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (bearerToken != null) {
            headers.setBearerAuth(bearerToken);
        }
        ResponseEntity<String> res = restTemplate.exchange(
                "http://localhost:" + port + path,
                method,
                new HttpEntity<>(body, headers),
                String.class
        );
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(res.getBody());
    }
}
