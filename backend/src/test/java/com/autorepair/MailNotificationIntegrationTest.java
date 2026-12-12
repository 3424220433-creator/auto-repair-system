package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class MailNotificationIntegrationTest extends AbstractIntegrationTest {

    @Test
    void appointmentEventsWriteNotificationLedger() throws Exception {
        JsonNode created = api(HttpMethod.POST, "/api/appointments", token("owner"),
                body("vehicleId", 1, "expectedTime", LocalDateTime.now().plusDays(2).toString(),
                        "problemDescription", "邮件提醒测试预约"), HttpStatus.OK);
        assertThat(created.at("/data/status").asText()).isEqualTo("PENDING");
        assertThat(count("SELECT COUNT(*) FROM notification_mail WHERE biz_type = 'APPOINTMENT'"))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT subject FROM notification_mail ORDER BY id DESC LIMIT 1", String.class))
                .contains("待受理");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM notification_mail ORDER BY id DESC LIMIT 1", String.class))
                .isEqualTo("SKIPPED");

        api(HttpMethod.POST, "/api/appointments/1/accept", token("advisor"), null, HttpStatus.OK);
        assertThat(count("SELECT COUNT(*) FROM notification_mail WHERE biz_type = 'APPOINTMENT'"))
                .isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT subject FROM notification_mail ORDER BY id DESC LIMIT 1", String.class))
                .contains("已受理");
    }

    @Test
    void rejectedAppointmentLedgerContainsReason() throws Exception {
        api(HttpMethod.POST, "/api/appointments/1/reject", token("advisor"),
                body("reason", "当日工位已满"), HttpStatus.OK);

        String content = jdbcTemplate.queryForObject(
                "SELECT content FROM notification_mail ORDER BY id DESC LIMIT 1", String.class);
        assertThat(content).contains("当日工位已满", "REJECTED");
    }
}
