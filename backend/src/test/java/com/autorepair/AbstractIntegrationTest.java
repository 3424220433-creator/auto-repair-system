package com.autorepair;

import com.autorepair.entity.User;
import com.autorepair.mapper.UserMapper;
import com.autorepair.security.JwtService;
import com.autorepair.security.LoginUserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {
    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected JdbcTemplate jdbcTemplate;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private LoginUserService loginUserService;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private DataSource dataSource;

    private final Map<String, String> tokenCache = new HashMap<>();

    @BeforeEach
    void resetDatabase() {
        List<String> tables = List.of("sys_audit_log", "work_order_attachment", "verification_code",
                "notification_mail", "work_order_log",
                "inventory_transaction", "quality_inspection",
                "settlement", "material_requisition_item", "material_requisition", "repair_item", "part",
                "repair_order", "appointment", "vehicle", "sys_role_permission", "sys_seed", "sys_user_role",
                "sys_permission", "sys_role", "sys_user");
        tables.forEach(table -> jdbcTemplate.update("DELETE FROM " + table));
        jdbcTemplate.update("DELETE FROM sqlite_sequence");
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.setSqlScriptEncoding("UTF-8");
        populator.addScripts(new ClassPathResource("data.sql"));
        populator.execute(dataSource);
        tokenCache.clear();
        assertThat(count("SELECT COUNT(*) FROM sys_user")).as("每个测试前必须重建用户数据").isEqualTo(7);
        assertThat(stock(1)).as("每个测试前必须恢复演示配件库存").isEqualTo(50);
    }

    protected String token(String username) {
        return tokenCache.computeIfAbsent(username, name -> {
            User user = userMapper.findByUsername(name);
            assertThat(user).as("测试用户 " + name + " 必须存在").isNotNull();
            return jwtService.generateToken(loginUserService.loadByUserId(user.getId()));
        });
    }

    protected JsonNode api(HttpMethod method, String path, String bearerToken, Object requestBody,
                           HttpStatus expectedStatus) throws Exception {
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.request(method, path);
        if (bearerToken != null) {
            request.header("Authorization", "Bearer " + bearerToken);
        }
        if (requestBody != null) {
            request.contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(requestBody));
        }
        MvcResult result = mockMvc.perform(request)
                .andExpect(status().is(expectedStatus.value()))
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        int expectedCode = expectedStatus.is2xxSuccessful() ? 0 : expectedStatus.value();
        assertThat(response.path("code").asInt()).isEqualTo(expectedCode);
        return response;
    }

    protected JsonNode registerOwner(String username, String password) throws Exception {
        JsonNode response = api(HttpMethod.POST, "/api/auth/register", null,
                body("username", username, "password", password, "realName", "测试车主" + username,
                        "phone", "13900000000"), HttpStatus.OK);
        assertThat(response.at("/data/roles").toString()).contains("OWNER");
        return response;
    }

    protected String registerAndLogin(String username, String password) throws Exception {
        registerOwner(username, password);
        return login(username, password);
    }

    protected String login(String username, String password) throws Exception {
        JsonNode response = api(HttpMethod.POST, "/api/auth/login", null,
                body("username", username, "password", password), HttpStatus.OK);
        assertThat(response.at("/data/token").asText()).isNotBlank();
        assertThat(response.at("/data/tokenType").asText()).isEqualTo("Bearer");
        return response.at("/data/token").asText();
    }

    protected long createRepairingOrder() throws Exception {
        JsonNode created = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", 1, "problemDescription", "测试维修工单", "technicianId", 4), HttpStatus.OK);
        long orderId = created.at("/data/id").asLong();
        assertThat(created.at("/data/status").asText()).isEqualTo("PENDING_RECEPTION");

        JsonNode inspecting = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/reception",
                token("advisor"), null, HttpStatus.OK);
        assertThat(inspecting.at("/data/status").asText()).isEqualTo("INSPECTING");

        JsonNode quoted = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/quote", token("advisor"),
                body("inspectionResult", "检测完成", "items", List.of(repairItem("基础维修", 2, 5000))),
                HttpStatus.OK);
        assertThat(quoted.at("/data/quoteTotalCents").asLong()).isEqualTo(10000);
        assertThat(quoted.at("/data/status").asText()).isEqualTo("QUOTE_PENDING");

        JsonNode repairing = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/confirm-quote",
                token("owner"), null, HttpStatus.OK);
        assertThat(repairing.at("/data/status").asText()).isEqualTo("REPAIRING");
        return orderId;
    }

    protected long createQualityPendingOrder() throws Exception {
        long orderId = createRepairingOrder();
        JsonNode response = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/submit-quality",
                token("technician"), null, HttpStatus.OK);
        assertThat(response.at("/data/status").asText()).isEqualTo("QUALITY_PENDING");
        return orderId;
    }

    protected long createSettlementPendingOrder() throws Exception {
        long orderId = createQualityPendingOrder();
        JsonNode response = api(HttpMethod.POST, "/api/quality-inspections", token("inspector"),
                body("orderId", orderId, "result", "PASSED", "remark", "质检通过"), HttpStatus.OK);
        assertThat(response.at("/data/result").asText()).isEqualTo("PASSED");
        assertThat(orderStatus(orderId)).isEqualTo("SETTLEMENT_PENDING");
        return orderId;
    }

    protected JsonNode createRequisition(long orderId, long partId, int quantity) throws Exception {
        JsonNode response = api(HttpMethod.POST, "/api/requisitions", token("technician"),
                body("orderId", orderId, "remark", "测试领料", "items",
                        List.of(body("partId", partId, "quantity", quantity))), HttpStatus.OK);
        assertThat(response.at("/data/status").asText()).isEqualTo("PENDING");
        assertThat(response.at("/data/items/0/requestedQuantity").asInt()).isEqualTo(quantity);
        return response;
    }

    protected JsonNode createIssuedRequisition(long orderId, long partId, int quantity) throws Exception {
        JsonNode created = createRequisition(orderId, partId, quantity);
        long requisitionId = created.at("/data/id").asLong();
        JsonNode issued = api(HttpMethod.POST, "/api/requisitions/" + requisitionId + "/issue",
                token("parts"), null, HttpStatus.OK);
        assertThat(issued.at("/data/status").asText()).isEqualTo("ISSUED");
        assertThat(issued.at("/data/items/0/issuedQuantity").asInt()).isEqualTo(quantity);
        return issued;
    }

    protected Map<String, Object> repairItem(String name, int quantity, long unitPriceCents) {
        return body("itemName", name, "description", "测试维修项目", "quantity", quantity,
                "unitPriceCents", unitPriceCents);
    }

    protected Map<String, Object> body(Object... keyValues) {
        assertThat(keyValues.length % 2).as("请求体键值必须成对").isZero();
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            result.put((String) keyValues[i], keyValues[i + 1]);
        }
        return result;
    }

    protected String orderStatus(long orderId) {
        return jdbcTemplate.queryForObject("SELECT status FROM repair_order WHERE id = ?", String.class, orderId);
    }

    protected int stock(long partId) {
        return jdbcTemplate.queryForObject("SELECT stock_quantity FROM part WHERE id = ?", Integer.class, partId);
    }

    protected long count(String sql, Object... args) {
        Long result = jdbcTemplate.queryForObject(sql, Long.class, args);
        assertThat(result).isNotNull();
        return result;
    }
}
