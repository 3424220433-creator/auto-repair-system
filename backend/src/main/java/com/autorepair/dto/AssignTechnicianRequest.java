package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

@Data
public class AssignTechnicianRequest {
    @NotNull
    private Long technicianId;
}
