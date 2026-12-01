package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

@Data
public class AppointmentRequest {
    @NotNull
    private Long vehicleId;
    @NotNull @Future
    private LocalDateTime expectedTime;
    @NotBlank @Size(max = 1000)
    private String problemDescription;
}
