package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class VerificationIntegrationTest extends AbstractIntegrationTest {
    @Test
    void ownerIssuesCodeThenAdvisorConsumesToAcceptAppointment() throws Exception {
        JsonNode issued = api(HttpMethod.POST, "/api/appointments/1/verification-code", token("owner"),
                null, HttpStatus.OK);
        String code = issued.at("/data/code").asText();
        assertThat(code).hasSize(12);
        assertThat(issued.at("/data/status").asText()).isEqualTo("ACTIVE");
        assertThat(issued.at("/data/qrContent").asText()).contains(code);
        assertThat(issued.at("/data/qrImageBase64").asText()).startsWith("iVBORw0KGgo");

        api(HttpMethod.POST, "/api/verifications/consume", token("owner"),
                body("code", code), HttpStatus.FORBIDDEN);
        api(HttpMethod.POST, "/api/verifications/consume", token("technician"),
                body("code", code), HttpStatus.FORBIDDEN);

        JsonNode consumed = api(HttpMethod.POST, "/api/verifications/consume", token("advisor"),
                body("code", code), HttpStatus.OK);
        assertThat(consumed.at("/data/bizId").asLong()).isEqualTo(1);
        assertThat(consumed.at("/data/appointmentNo").asText()).isEqualTo("APPT-DEMO-001");
        assertThat(consumed.at("/data/appointmentStatus").asText()).isEqualTo("ACCEPTED");
        assertThat(jdbcTemplate.queryForObject("SELECT status FROM appointment WHERE id = 1", String.class))
                .isEqualTo("ACCEPTED");

        JsonNode reused = api(HttpMethod.POST, "/api/verifications/consume", token("advisor"),
                body("code", code), HttpStatus.CONFLICT);
        assertThat(reused.path("message").asText()).contains("已使用");
    }

    @Test
    void regeneratingCodeRevokesThePreviousOne() throws Exception {
        String first = api(HttpMethod.POST, "/api/appointments/1/verification-code", token("owner"),
                null, HttpStatus.OK).at("/data/code").asText();
        String second = api(HttpMethod.POST, "/api/appointments/1/verification-code", token("owner"),
                null, HttpStatus.OK).at("/data/code").asText();
        assertThat(second).isNotEqualTo(first);
        assertThat(count("SELECT COUNT(*) FROM verification_code WHERE biz_id = 1 AND status = 'REVOKED'"))
                .isEqualTo(1);

        api(HttpMethod.POST, "/api/verifications/consume", token("advisor"),
                body("code", first), HttpStatus.CONFLICT);
        api(HttpMethod.POST, "/api/verifications/consume", token("advisor"),
                body("code", second), HttpStatus.OK);
    }

    @Test
    void expiredCodeIsRejected() throws Exception {
        createOwnerAppointment();
        String code = api(HttpMethod.POST, "/api/appointments/2/verification-code", token("owner"),
                null, HttpStatus.OK).at("/data/code").asText();
        jdbcTemplate.update("UPDATE verification_code SET expire_at = ? WHERE code = ?",
                "2000-01-01 00:00:00", code);

        JsonNode expired = api(HttpMethod.POST, "/api/verifications/consume", token("advisor"),
                body("code", code), HttpStatus.CONFLICT);
        assertThat(expired.path("message").asText()).contains("过期");
    }

    @Test
    void codeCannotBeIssuedForCancelledAppointment() throws Exception {
        api(HttpMethod.POST, "/api/appointments/1/cancel", token("owner"), null, HttpStatus.OK);
        JsonNode response = api(HttpMethod.POST, "/api/appointments/1/verification-code", token("owner"),
                null, HttpStatus.CONFLICT);
        assertThat(response.path("message").asText()).contains("不能生成核销码");
    }

    @Test
    void issueAndConsumeRequireDedicatedPermissions() throws Exception {
        api(HttpMethod.POST, "/api/appointments/1/verification-code", token("technician"), null,
                HttpStatus.FORBIDDEN);
        api(HttpMethod.POST, "/api/appointments/1/verification-code", token("inspector"), null,
                HttpStatus.FORBIDDEN);
        api(HttpMethod.POST, "/api/verifications/consume", token("cashier"),
                body("code", "ABCDEFGHJKLM"), HttpStatus.FORBIDDEN);
    }

    private void createOwnerAppointment() throws Exception {
        JsonNode created = api(HttpMethod.POST, "/api/appointments", token("owner"),
                body("vehicleId", 1, "expectedTime", LocalDateTime.now().plusDays(2).toString(),
                        "problemDescription", "核销码测试预约"), HttpStatus.OK);
        assertThat(created.at("/data/status").asText()).isEqualTo("PENDING");
    }
}
