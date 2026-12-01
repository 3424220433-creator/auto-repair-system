package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

@Data
public class PermissionIdsRequest {
    @NotNull
    private Set<Long> permissionIds;
}
