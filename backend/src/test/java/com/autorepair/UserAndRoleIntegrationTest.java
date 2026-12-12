package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UserAndRoleIntegrationTest extends AbstractIntegrationTest {

    @Test
    void adminCanCreateUpdateFilterGetAndSoftDeleteUser() throws Exception {
        JsonNode created = api(HttpMethod.POST, "/api/users", token("admin"),
                body("username", "staff_one", "password", "Staff123", "realName", "初始姓名",
                        "phone", "13700000001", "roleIds", List.of(3)), HttpStatus.OK);
        long userId = created.at("/data/id").asLong();
        assertThat(created.at("/data/roleCodes").toString()).contains("ADVISOR");

        JsonNode updated = api(HttpMethod.PUT, "/api/users/" + userId, token("admin"),
                body("realName", "更新后的姓名", "phone", "13700000002"), HttpStatus.OK);
        assertThat(updated.at("/data/realName").asText()).isEqualTo("更新后的姓名");
        assertThat(updated.at("/data/phone").asText()).isEqualTo("13700000002");

        JsonNode filtered = api(HttpMethod.GET,
                "/api/users?keyword=staff_one&enabled=true&page=1&size=1", token("admin"), null, HttpStatus.OK);
        assertThat(filtered.at("/data/total").asLong()).isEqualTo(1);
        assertThat(filtered.at("/data/records/0/id").asLong()).isEqualTo(userId);
        assertThat(filtered.at("/data/records").size()).isEqualTo(1);

        JsonNode fetched = api(HttpMethod.GET, "/api/users/" + userId, token("admin"), null, HttpStatus.OK);
        assertThat(fetched.at("/data/username").asText()).isEqualTo("staff_one");
        api(HttpMethod.DELETE, "/api/users/" + userId, token("admin"), null, HttpStatus.OK);

        assertThat(count("SELECT COUNT(*) FROM sys_user WHERE id = ? AND deleted = 1 AND enabled = 0", userId))
                .isEqualTo(1);
        api(HttpMethod.GET, "/api/users/" + userId, token("admin"), null, HttpStatus.NOT_FOUND);
        assertThat(count("SELECT COUNT(*) FROM sys_user_role WHERE user_id = ?", userId)).isEqualTo(1);
    }

    @Test
    void userCreationRejectsDuplicateWeakPasswordAndUnknownRole() throws Exception {
        api(HttpMethod.POST, "/api/users", token("admin"),
                body("username", "staff_two", "password", "Staff123", "realName", "员工",
                        "roleIds", List.of(2)), HttpStatus.OK);

        JsonNode duplicate = api(HttpMethod.POST, "/api/users", token("admin"),
                body("username", "staff_two", "password", "Staff123", "realName", "重复",
                        "roleIds", List.of(2)), HttpStatus.CONFLICT);
        JsonNode weakPassword = api(HttpMethod.POST, "/api/users", token("admin"),
                body("username", "weak_user", "password", "123456", "realName", "弱密码",
                        "roleIds", List.of(2)), HttpStatus.BAD_REQUEST);
        JsonNode unknownRole = api(HttpMethod.POST, "/api/users", token("admin"),
                body("username", "unknown_role", "password", "Staff123", "realName", "无角色",
                        "roleIds", List.of(9999)), HttpStatus.BAD_REQUEST);

        assertThat(duplicate.path("message").asText()).isEqualTo("用户名已存在");
        assertThat(weakPassword.path("message").asText()).contains("密码须为6-64位");
        assertThat(unknownRole.path("message").asText()).isEqualTo("角色列表无效");
        assertThat(count("SELECT COUNT(*) FROM sys_user WHERE username IN ('weak_user', 'unknown_role')")).isZero();
    }

    @Test
    void assigningRolesInvalidatesOldTokenAndNewLoginHasNewCapabilities() throws Exception {
        String oldToken = registerAndLogin("role_target", "Passw0rd");
        long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM sys_user WHERE username = 'role_target'", Long.class);
        api(HttpMethod.POST, "/api/parts", oldToken,
                body("partNo", "ROLE-BEFORE", "name", "无权限配件", "unit", "个",
                        "salePriceCents", 100, "minStock", 0), HttpStatus.FORBIDDEN);

        JsonNode assigned = api(HttpMethod.PUT, "/api/users/" + userId + "/roles", token("admin"),
                body("roleIds", List.of(5)), HttpStatus.OK);
        assertThat(assigned.at("/data/roleCodes").toString()).contains("PARTS_MANAGER").doesNotContain("OWNER");
        api(HttpMethod.GET, "/api/auth/me", oldToken, null, HttpStatus.UNAUTHORIZED);

        String newToken = login("role_target", "Passw0rd");
        JsonNode me = api(HttpMethod.GET, "/api/auth/me", newToken, null, HttpStatus.OK);
        assertThat(me.at("/data/permissions").toString()).contains("part:create");
        JsonNode part = api(HttpMethod.POST, "/api/parts", newToken,
                body("partNo", "ROLE-AFTER", "name", "授权后配件", "unit", "个",
                        "salePriceCents", 100, "minStock", 0), HttpStatus.OK);
        assertThat(part.at("/data/partNo").asText()).isEqualTo("ROLE-AFTER");
    }

    @Test
    void disablingUserInvalidatesTokenAndLoginUntilReenabled() throws Exception {
        String bearerToken = registerAndLogin("status_target", "Passw0rd");
        long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM sys_user WHERE username = 'status_target'", Long.class);

        JsonNode disabled = api(HttpMethod.PUT, "/api/users/" + userId + "/status", token("admin"),
                body("enabled", false), HttpStatus.OK);
        assertThat(disabled.at("/data/enabled").asBoolean()).isFalse();
        api(HttpMethod.GET, "/api/auth/me", bearerToken, null, HttpStatus.UNAUTHORIZED);
        JsonNode loginDisabled = api(HttpMethod.POST, "/api/auth/login", null,
                body("username", "status_target", "password", "Passw0rd"), HttpStatus.UNAUTHORIZED);
        assertThat(loginDisabled.path("message").asText()).isEqualTo("用户名或密码错误");

        JsonNode enabled = api(HttpMethod.PUT, "/api/users/" + userId + "/status", token("admin"),
                body("enabled", true), HttpStatus.OK);
        assertThat(enabled.at("/data/enabled").asBoolean()).isTrue();
        String newToken = login("status_target", "Passw0rd");
        assertThat(api(HttpMethod.GET, "/api/auth/me", newToken, null, HttpStatus.OK)
                .at("/data/username").asText()).isEqualTo("status_target");
    }

    @Test
    void administratorCannotDisableOrDeleteOwnAccount() throws Exception {
        JsonNode disableSelf = api(HttpMethod.PUT, "/api/users/1/status", token("admin"),
                body("enabled", false), HttpStatus.CONFLICT);
        JsonNode deleteSelf = api(HttpMethod.DELETE, "/api/users/1", token("admin"), null, HttpStatus.CONFLICT);

        assertThat(disableSelf.path("message").asText()).isEqualTo("不能禁用当前登录用户");
        assertThat(deleteSelf.path("message").asText()).isEqualTo("不能删除当前登录用户");
        assertThat(jdbcTemplate.queryForObject("SELECT enabled FROM sys_user WHERE id = 1", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void roleLifecycleChecksDuplicateCodesAndAssignedRoleDeletion() throws Exception {
        JsonNode created = api(HttpMethod.POST, "/api/roles", token("admin"),
                body("code", "TEST_MANAGER", "name", "测试角色", "description", "初始描述"), HttpStatus.OK);
        long roleId = created.at("/data/id").asLong();
        assertThat(created.at("/data/permissionIds").size()).isZero();

        JsonNode duplicateCreate = api(HttpMethod.POST, "/api/roles", token("admin"),
                body("code", "TEST_MANAGER", "name", "重复角色"), HttpStatus.CONFLICT);
        JsonNode duplicateUpdate = api(HttpMethod.PUT, "/api/roles/" + roleId, token("admin"),
                body("code", "OWNER", "name", "冲突代码"), HttpStatus.CONFLICT);
        assertThat(duplicateCreate.path("message").asText()).isEqualTo("角色代码已存在");
        assertThat(duplicateUpdate.path("message").asText()).isEqualTo("角色代码已存在");

        JsonNode updated = api(HttpMethod.PUT, "/api/roles/" + roleId, token("admin"),
                body("code", "TEST_MANAGER_2", "name", "更新角色", "description", "更新描述"), HttpStatus.OK);
        assertThat(updated.at("/data/code").asText()).isEqualTo("TEST_MANAGER_2");
        JsonNode fetched = api(HttpMethod.GET, "/api/roles/" + roleId, token("admin"), null, HttpStatus.OK);
        assertThat(fetched.at("/data/name").asText()).isEqualTo("更新角色");
        assertThat(api(HttpMethod.GET, "/api/roles", token("admin"), null, HttpStatus.OK)
                .at("/data").toString()).contains("TEST_MANAGER_2");

        JsonNode user = api(HttpMethod.POST, "/api/users", token("admin"),
                body("username", "role_holder", "password", "Role1234", "realName", "角色使用者",
                        "roleIds", List.of(roleId)), HttpStatus.OK);
        long userId = user.at("/data/id").asLong();
        JsonNode assignedDeletion = api(HttpMethod.DELETE, "/api/roles/" + roleId, token("admin"), null,
                HttpStatus.CONFLICT);
        assertThat(assignedDeletion.path("message").asText()).isEqualTo("角色仍分配给用户，不能删除");

        api(HttpMethod.PUT, "/api/users/" + userId + "/roles", token("admin"),
                body("roleIds", List.of(2)), HttpStatus.OK);
        api(HttpMethod.DELETE, "/api/roles/" + roleId, token("admin"), null, HttpStatus.OK);
        api(HttpMethod.GET, "/api/roles/" + roleId, token("admin"), null, HttpStatus.NOT_FOUND);
        assertThat(count("SELECT COUNT(*) FROM sys_role_permission WHERE role_id = ?", roleId)).isZero();
    }

    @Test
    void rolePermissionChangesTakeEffectOnExistingTokenWithoutRelogin() throws Exception {
        JsonNode role = api(HttpMethod.POST, "/api/roles", token("admin"),
                body("code", "LIMITED_USER", "name", "动态权限角色"), HttpStatus.OK);
        long roleId = role.at("/data/id").asLong();
        api(HttpMethod.POST, "/api/users", token("admin"),
                body("username", "dynamic_user", "password", "Role1234", "realName", "动态权限用户",
                        "roleIds", List.of(roleId)), HttpStatus.OK);
        String bearerToken = login("dynamic_user", "Role1234");
        api(HttpMethod.GET, "/api/parts", bearerToken, null, HttpStatus.FORBIDDEN);

        JsonNode assigned = api(HttpMethod.PUT, "/api/roles/" + roleId + "/permissions", token("admin"),
                body("permissionIds", List.of(35, 36)), HttpStatus.OK);
        assertThat(assigned.at("/data/permissionCodes").toString()).contains("part:read", "part:create");
        JsonNode permissions = api(HttpMethod.GET, "/api/permissions", token("admin"), null, HttpStatus.OK);
        assertThat(permissions.at("/data").size()).isEqualTo(56);
        assertThat(permissions.at("/data").toString())
                .contains("dashboard:read", "work-order:attachment", "verification:issue", "verification:consume");

        JsonNode list = api(HttpMethod.GET, "/api/parts", bearerToken, null, HttpStatus.OK);
        assertThat(list.at("/data/total").asLong()).isEqualTo(2);
        api(HttpMethod.POST, "/api/parts", bearerToken,
                body("partNo", "DYNAMIC-001", "name", "动态权限配件", "unit", "个",
                        "salePriceCents", 500, "minStock", 1), HttpStatus.OK);

        JsonNode revoked = api(HttpMethod.PUT, "/api/roles/" + roleId + "/permissions", token("admin"),
                body("permissionIds", List.of()), HttpStatus.OK);
        assertThat(revoked.at("/data/permissionIds").size()).isZero();
        api(HttpMethod.GET, "/api/parts", bearerToken, null, HttpStatus.FORBIDDEN);
        JsonNode invalid = api(HttpMethod.PUT, "/api/roles/" + roleId + "/permissions", token("admin"),
                body("permissionIds", List.of(9999)), HttpStatus.BAD_REQUEST);
        assertThat(invalid.path("message").asText()).isEqualTo("权限列表无效");
    }
}
