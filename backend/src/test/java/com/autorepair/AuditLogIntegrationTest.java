package com.autorepair;

import com.autorepair.security.RefreshTokenService;
import com.autorepair.service.LoginAttemptService;
import com.autorepair.service.RateLimitService;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class AuditLogIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private LoginAttemptService loginAttemptService;

    @Autowired
    private RateLimitService rateLimitService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @BeforeEach
    @AfterEach
    void resetSecurityState() {
        loginAttemptService.clearAll();
        rateLimitService.clearAll();
        refreshTokenService.clearAll();
    }

    @Test
    void anonymousAndNonAdminCannotQueryAuditLogs() throws Exception {
        api(HttpMethod.GET, "/api/audit-logs", null, null, HttpStatus.UNAUTHORIZED);

        String ownerToken = registerAndLogin("audit_owner", "Passw0rd");
        api(HttpMethod.GET, "/api/audit-logs", ownerToken, null, HttpStatus.FORBIDDEN);
    }

    @Test
    void aopRecordsSuccessAndFailureWithoutExposingPasswordsAndSupportsFiltering() throws Exception {
        registerOwner("audit_user", "Passw0rd");
        login("audit_user", "Passw0rd");
        api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "audit_user", "password", "WrongSecret1"), HttpStatus.UNAUTHORIZED);

        String userToken = login("audit_user", "Passw0rd");
        api(HttpMethod.PUT, "/api/profile/password", userToken,
                body("oldPassword", "Passw0rd", "newPassword", "NewSecret2"), HttpStatus.OK);

        // Verify raw passwords are never written to sys_audit_log
        Integer leaked = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_audit_log WHERE error_message LIKE '%WrongSecret1%' OR error_message LIKE '%NewSecret2%'",
                Integer.class);
        assertThat(leaked).isZero();

        JsonNode allLogs = api(HttpMethod.GET, "/api/audit-logs?page=1&size=20&operatorUsername=audit_user",
                token("admin"), null, HttpStatus.OK);
        assertThat(allLogs.at("/data/total").asLong()).isGreaterThanOrEqualTo(5L);

        JsonNode failedLogins = api(HttpMethod.GET,
                "/api/audit-logs?page=1&size=10&module=认证&operatorUsername=audit_user&success=false",
                token("admin"), null, HttpStatus.OK);
        assertThat(failedLogins.at("/data/total").asLong()).isEqualTo(1L);
        assertThat(failedLogins.at("/data/records/0/action").asText()).isEqualTo("用户登录");
        assertThat(failedLogins.at("/data/records/0/errorMessage").asText()).isEqualTo("用户名或密码错误");

        JsonNode passwordLogs = api(HttpMethod.GET,
                "/api/audit-logs?page=1&size=10&module=个人中心&operatorUsername=audit_user&success=true",
                token("admin"), null, HttpStatus.OK);
        assertThat(passwordLogs.at("/data/total").asLong()).isEqualTo(1L);
        assertThat(passwordLogs.at("/data/records/0/action").asText()).isEqualTo("修改登录密码");
        assertThat(passwordLogs.at("/data/records/0/operatorId").asLong()).isPositive();
    }
}
