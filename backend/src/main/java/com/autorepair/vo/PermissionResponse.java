package com.autorepair.vo;

import com.autorepair.entity.Permission;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PermissionResponse {
    private Long id;
    private String code;
    private String name;
    private String description;

    public static PermissionResponse from(Permission permission) {
        return new PermissionResponse(permission.getId(), permission.getCode(), permission.getName(),
                permission.getDescription());
    }
}
