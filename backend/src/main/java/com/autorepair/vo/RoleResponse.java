package com.autorepair.vo;

import com.autorepair.entity.Permission;
import com.autorepair.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
public class RoleResponse {
    private Long id;
    private String code;
    private String name;
    private String description;
    private List<Long> permissionIds;
    private List<String> permissionCodes;

    public static RoleResponse from(Role role, List<Permission> permissions) {
        return new RoleResponse(role.getId(), role.getCode(), role.getName(), role.getDescription(),
                permissions.stream().map(Permission::getId).collect(Collectors.toList()),
                permissions.stream().map(Permission::getCode).collect(Collectors.toList()));
    }
}
