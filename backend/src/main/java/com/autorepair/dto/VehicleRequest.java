package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Data
public class VehicleRequest {
    private Long ownerId;
    @NotBlank @Size(max = 20)
    private String plateNumber;
    @Size(max = 30)
    private String vin;
    @NotBlank @Size(max = 50)
    private String brand;
    @NotBlank @Size(max = 50)
    private String model;
    @Min(1900)
    private Integer modelYear;
    @NotNull @Min(0)
    private Integer mileage;
}
