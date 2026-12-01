package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
public class UserUpdateRequest {
    @NotBlank
    @Size(max = 50)
    private String realName;
    @Size(max = 20)
    private String phone;
}
