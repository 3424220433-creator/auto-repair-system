package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Data
public class WorkOrderCreateRequest {
    @NotNull
    private Long vehicleId;
    @NotBlank @Size(max = 1000)
    private String problemDescription;
    private Long technicianId;
}
