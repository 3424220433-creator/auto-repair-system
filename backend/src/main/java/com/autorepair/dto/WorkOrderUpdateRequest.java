package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
public class WorkOrderUpdateRequest {
    @NotBlank @Size(max = 1000)
    private String problemDescription;
}
