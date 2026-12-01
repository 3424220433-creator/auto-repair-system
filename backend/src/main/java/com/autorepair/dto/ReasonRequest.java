package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
public class ReasonRequest {
    @NotBlank @Size(max = 500)
    private String reason;
}
