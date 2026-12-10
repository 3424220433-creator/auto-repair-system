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

class ProfileAndSecurityIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private LoginAttemptService loginAttemptService;

    @Autowired
    private RateLimitService rateLimitService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @BeforeEach
    @AfterEach
    void clearSecurityState() {
        loginAttemptService.clearAll();
        rateLimitService.clearAll();
        refreshTokenService.clearAll();
    }

    @Test
    void anonymousCannotAccessProfile() throws Exception {
        JsonNode response = api(HttpMethod.GET, "/api/profile", null, null, HttpStatus.UNAUTHORIZED);
        assertThat(response.path("message").asText()).isEqualTo("请先登录");
    }

    @Test
    void userCanViewAndUpdateOwnProfileWithoutExposingSensitiveFields() throws Exception {
        String token = registerAndLogin("profile_owner", "Passw0rd");

        JsonNode initial = api(HttpMethod.GET, "/api/profile", token, null, HttpStatus.OK);
        assertThat(initial.at("/data/username").asText()).isEqualTo("profile_owner");
        assertThat(initial.at("/data/roles/0").asText()).isEqualTo("OWNER");
        assertThat(initial.at("/data/permissions").toString()).contains("vehicle:read");
        assertThat(initial.at("/data").has("passwordHash")).isFalse();
        assertThat(initial.at("/data").has("tokenVersion")).isFalse();

        JsonNode updated = api(HttpMethod.PUT, "/api/profile", token,
                body("realName", "李明", "phone", "13812345678"), HttpStatus.OK);
        assertThat(updated.at("/data/realName").asText()).isEqualTo("李明");
        assertThat(updated.at("/data/phone").asText()).isEqualTo("13812345678");

        String dbRealName = jdbcTemplate.queryForObject(
                "SELECT real_name FROM sys_user WHERE username = 'profile_owner'", String.class);
        assertThat(dbRealName).isEqualTo("李明");

        api(HttpMethod.PUT, "/api/profile", token,
                body("realName", " ", "phone", "13812345678"), HttpStatus.BAD_REQUEST);
    }

    @Test
    void changePasswordInvalidatesExistingTokensAndRequiresNewPassword() throws Exception {
        String oldToken = registerAndLogin("pwd_owner", "Passw0rd");

        api(HttpMethod.PUT, "/api/profile/password", oldToken,
                body("oldPassword", "Passw0rd", "newPassword", "NewPass123"), HttpStatus.OK);

        JsonNode oldTokenCheck = api(HttpMethod.GET, "/api/profile", oldToken, null, HttpStatus.UNAUTHORIZED);
        assertThat(oldTokenCheck.path("message").asText()).isEqualTo("登录凭证已失效，请重新登录");

        api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "pwd_owner", "password", "Passw0rd"), HttpStatus.UNAUTHORIZED);

        String newToken = login("pwd_owner", "NewPass123");
        JsonNode profile = api(HttpMethod.GET, "/api/profile", newToken, null, HttpStatus.OK);
        assertThat(profile.at("/data/username").asText()).isEqualTo("pwd_owner");
    }

    @Test
    void changePasswordValidatesOldPasswordStrengthAndDifference() throws Exception {
        String token = registerAndLogin("pwd_validate", "Passw0rd");

        JsonNode wrongOld = api(HttpMethod.PUT, "/api/profile/password", token,
                body("oldPassword", "Wrong123", "newPassword", "NewPass123"), HttpStatus.BAD_REQUEST);
        assertThat(wrongOld.path("message").asText()).isEqualTo("原密码不正确");

        JsonNode samePassword = api(HttpMethod.PUT, "/api/profile/password", token,
                body("oldPassword", "Passw0rd", "newPassword", "Passw0rd"), HttpStatus.BAD_REQUEST);
        assertThat(samePassword.path("message").asText()).isEqualTo("新密码不能与原密码相同");

        api(HttpMethod.PUT, "/api/profile/password", token,
                body("oldPassword", "Passw0rd", "newPassword", "123456"), HttpStatus.BAD_REQUEST);
    }

    @Test
    void consecutiveFailedLoginsLockUserTemporarily() throws Exception {
        registerOwner("lock_user", "Passw0rd");

        for (int i = 0; i < 5; i++) {
            api(HttpMethod.POST, "/api/auth/login", null,
                    body("username", "lock_user", "password", "Wrong999"), HttpStatus.UNAUTHORIZED);
        }

        JsonNode locked = api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "lock_user", "password", "Passw0rd"), HttpStatus.TOO_MANY_REQUESTS);
        assertThat(locked.path("message").asText()).contains("登录失败次数过多");
    }

    @Test
    void refreshTokenRotatesSingleUseAndRejectsReuseOrLoggedOutSession() throws Exception {
        registerOwner("refresh_user", "Passw0rd");
        JsonNode loginRes = api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "refresh_user", "password", "Passw0rd"), HttpStatus.OK);
        String access1 = loginRes.at("/data/token").asText();
        String refresh1 = loginRes.at("/data/refreshToken").asText();
        assertThat(refresh1).isNotBlank();
        assertThat(loginRes.at("/data/refreshExpiresIn").asLong()).isPositive();

        // Refresh token cannot be used directly as Bearer access token
        JsonNode misused = api(HttpMethod.GET, "/api/profile", refresh1, null, HttpStatus.UNAUTHORIZED);
        assertThat(misused.path("message").asText()).contains("访问凭证");

        // Rotating refresh1 yields new access2 + refresh2
        JsonNode refreshed = api(HttpMethod.POST, "/api/auth/refresh", null,
                body("refreshToken", refresh1), HttpStatus.OK);
        String access2 = refreshed.at("/data/token").asText();
        String refresh2 = refreshed.at("/data/refreshToken").asText();
        assertThat(access2).isNotBlank();
        assertThat(refresh2).isNotBlank().isNotEqualTo(refresh1);
        api(HttpMethod.GET, "/api/profile", access2, null, HttpStatus.OK);

        // Replaying already-rotated refresh1 triggers 401 and revokes access2
        api(HttpMethod.POST, "/api/auth/refresh", null,
                body("refreshToken", refresh1), HttpStatus.UNAUTHORIZED);
        api(HttpMethod.GET, "/api/profile", access2, null, HttpStatus.UNAUTHORIZED);
        api(HttpMethod.GET, "/api/profile", access1, null, HttpStatus.UNAUTHORIZED);

        // Logout invalidates refresh token as well
        JsonNode relogin = api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "refresh_user", "password", "Passw0rd"), HttpStatus.OK);
        String access3 = relogin.at("/data/token").asText();
        String refresh3 = relogin.at("/data/refreshToken").asText();
        api(HttpMethod.POST, "/api/auth/logout", access3, null, HttpStatus.OK);
        api(HttpMethod.POST, "/api/auth/refresh", null,
                body("refreshToken", refresh3), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void rateLimitBlocksExcessivePasswordChangeRequests() throws Exception {
        String token = registerAndLogin("ratelimit_user", "Passw0rd");

        for (int i = 0; i < 10; i++) {
            api(HttpMethod.PUT, "/api/profile/password", token,
                    body("oldPassword", "Wrong123", "newPassword", "NewPass123"), HttpStatus.BAD_REQUEST);
        }

        JsonNode blocked = api(HttpMethod.PUT, "/api/profile/password", token,
                body("oldPassword", "Wrong123", "newPassword", "NewPass123"), HttpStatus.TOO_MANY_REQUESTS);
        assertThat(blocked.path("message").asText()).contains("请求过于频繁");
    }
}
