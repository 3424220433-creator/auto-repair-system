package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Data
public class RoleRequest {
    @NotBlank
    @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,29}$", message = "角色代码须为2-30位大写字母、数字或下划线")
    private String code;
    @NotBlank
    @Size(max = 50)
    private String name;
    @Size(max = 200)
    private String description;
}
