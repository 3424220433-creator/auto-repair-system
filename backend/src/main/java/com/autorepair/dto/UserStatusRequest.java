package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

@Data
public class UserStatusRequest {
    @NotNull
    private Boolean enabled;
}
