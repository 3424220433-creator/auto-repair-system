package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotEmpty;
import java.util.Set;

@Data
public class RoleIdsRequest {
    @NotEmpty
    private Set<Long> roleIds;
}
