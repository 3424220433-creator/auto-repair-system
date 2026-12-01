package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

@Data
public class UserCreateRequest {
    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9_]{3,30}$", message = "用户名格式不正确")
    private String username;
    @NotBlank
    private String password;
    @NotBlank
    @Size(max = 50)
    private String realName;
    @Size(max = 20)
    private String phone;
    @NotEmpty
    private Set<Long> roleIds;
}
