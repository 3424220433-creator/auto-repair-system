package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthAndSecurityIntegrationTest extends AbstractIntegrationTest {

    @Test
    void registerCreatesEnabledOwnerWithEncodedPassword() throws Exception {
        JsonNode registered = registerOwner("new_owner", "Passw0rd");

        assertThat(registered.at("/data/username").asText()).isEqualTo("new_owner");
        assertThat(registered.at("/data/id").asLong()).isPositive();
        assertThat(registered.at("/data/roles/0").asText()).isEqualTo("OWNER");
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM sys_user WHERE username = 'new_owner'", String.class);
        assertThat(passwordHash).isNotEqualTo("Passw0rd").startsWith("$2");
        assertThat(count("SELECT COUNT(*) FROM sys_user_role ur JOIN sys_role r ON r.id = ur.role_id " +
                "JOIN sys_user u ON u.id = ur.user_id WHERE u.username = 'new_owner' AND r.code = 'OWNER'"))
                .isEqualTo(1);

        String bearerToken = login("new_owner", "Passw0rd");
        JsonNode me = api(HttpMethod.GET, "/api/auth/me", bearerToken, null, HttpStatus.OK);
        assertThat(me.at("/data/username").asText()).isEqualTo("new_owner");
        assertThat(me.at("/data/permissions").toString()).contains("vehicle:create");
    }

    @Test
    void registerRejectsDuplicateUsernameWithoutCreatingSecondUser() throws Exception {
        registerOwner("duplicate_user", "Passw0rd");

        JsonNode duplicate = api(HttpMethod.POST, "/api/auth/register", null,
                body("username", "duplicate_user", "password", "Another1", "realName", "重复用户"),
                HttpStatus.CONFLICT);

        assertThat(duplicate.path("message").asText()).isEqualTo("用户名已存在");
        assertThat(count("SELECT COUNT(*) FROM sys_user WHERE username = 'duplicate_user'")).isEqualTo(1);
    }

    @Test
    void registerValidatesUsernameAndPasswordAndDoesNotPersistInvalidInput() throws Exception {
        JsonNode invalidUsername = api(HttpMethod.POST, "/api/auth/register", null,
                body("username", "bad-name", "password", "Passw0rd", "realName", "非法用户名"),
                HttpStatus.BAD_REQUEST);
        JsonNode invalidPassword = api(HttpMethod.POST, "/api/auth/register", null,
                body("username", "valid_name", "password", "123456", "realName", "弱密码"),
                HttpStatus.BAD_REQUEST);

        assertThat(invalidUsername.path("message").asText()).contains("username");
        assertThat(invalidPassword.path("message").asText()).contains("密码须为6-64位且同时包含字母和数字");
        assertThat(count("SELECT COUNT(*) FROM sys_user WHERE username IN ('bad-name', 'valid_name')")).isZero();
    }

    @Test
    void loginSucceedsWithRegisteredCredentialsAndFailuresUseOneMessage() throws Exception {
        registerOwner("login_user", "Passw0rd");
        String bearerToken = login("login_user", "Passw0rd");

        JsonNode wrongPassword = api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "login_user", "password", "Wrong123"), HttpStatus.UNAUTHORIZED);
        JsonNode unknownUser = api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "nobody_here", "password", "Wrong123"), HttpStatus.UNAUTHORIZED);

        assertThat(wrongPassword.path("message").asText()).isEqualTo("用户名或密码错误");
        assertThat(unknownUser.path("message").asText()).isEqualTo(wrongPassword.path("message").asText());
        JsonNode me = api(HttpMethod.GET, "/api/auth/me", bearerToken, null, HttpStatus.OK);
        assertThat(me.at("/data/username").asText()).isEqualTo("login_user");
    }

    @Test
    void logoutIncrementsTokenVersionAndRejectsOldToken() throws Exception {
        String oldToken = registerAndLogin("logout_user", "Passw0rd");
        api(HttpMethod.GET, "/api/auth/me", oldToken, null, HttpStatus.OK);

        api(HttpMethod.POST, "/api/auth/logout", oldToken, null, HttpStatus.OK);
        JsonNode rejected = api(HttpMethod.GET, "/api/auth/me", oldToken, null, HttpStatus.UNAUTHORIZED);

        assertThat(rejected.path("message").asText()).isEqualTo("登录凭证已失效，请重新登录");
        String newToken = login("logout_user", "Passw0rd");
        assertThat(newToken).isNotEqualTo(oldToken);
        JsonNode me = api(HttpMethod.GET, "/api/auth/me", newToken, null, HttpStatus.OK);
        assertThat(me.at("/data/username").asText()).isEqualTo("logout_user");
    }

    @Test
    void malformedTokenIsRejectedWithoutAuthenticatingRequest() throws Exception {
        JsonNode response = api(HttpMethod.GET, "/api/auth/me", "not-a-valid-jwt", null,
                HttpStatus.UNAUTHORIZED);

        assertThat(response.path("message").asText()).isEqualTo("登录凭证无效或已过期");
    }

    @Test
    void anonymousRequestGets401AndAuthenticatedOwnerWithoutPermissionGets403() throws Exception {
        String ownerToken = registerAndLogin("security_owner", "Passw0rd");

        JsonNode anonymous = api(HttpMethod.GET, "/api/parts", null, null, HttpStatus.UNAUTHORIZED);
        JsonNode forbidden = api(HttpMethod.GET, "/api/users", ownerToken, null, HttpStatus.FORBIDDEN);

        assertThat(anonymous.path("message").asText()).isEqualTo("请先登录");
        assertThat(forbidden.path("message").asText()).isEqualTo("没有执行该操作的权限");
    }

    @Test
    void ownerCannotReadUpdateOrDeleteAnotherOwnersVehicle() throws Exception {
        String otherOwner = registerAndLogin("other_owner", "Passw0rd");

        JsonNode read = api(HttpMethod.GET, "/api/vehicles/1", otherOwner, null, HttpStatus.FORBIDDEN);
        JsonNode update = api(HttpMethod.PUT, "/api/vehicles/1", otherOwner,
                body("plateNumber", "沪OTHER1", "brand", "品牌", "model", "车型", "mileage", 100),
                HttpStatus.FORBIDDEN);
        JsonNode delete = api(HttpMethod.DELETE, "/api/vehicles/1", otherOwner, null, HttpStatus.FORBIDDEN);

        assertThat(read.path("message").asText()).isEqualTo("不能访问其他车主的车辆");
        assertThat(update.path("message").asText()).isEqualTo(read.path("message").asText());
        assertThat(delete.path("message").asText()).isEqualTo(read.path("message").asText());
        assertThat(jdbcTemplate.queryForObject("SELECT plate_number FROM vehicle WHERE id = 1", String.class))
                .isEqualTo("沪DEMO01");
    }

    @Test
    void malformedJsonReturns400WithoutLeakingStackTrace() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("请求体格式错误或 JSON 无法解析"));
    }

    @Test
    void unknownApiEndpointReturns404InsteadOf500() throws Exception {
        JsonNode notFound = api(HttpMethod.GET, "/api/does-not-exist", token("admin"), null, HttpStatus.NOT_FOUND);
        assertThat(notFound.path("code").asInt()).isEqualTo(404);
        assertThat(notFound.path("message").asText()).isEqualTo("请求的接口不存在");
    }
}
