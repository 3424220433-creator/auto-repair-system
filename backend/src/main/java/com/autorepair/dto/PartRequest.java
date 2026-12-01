package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Data
public class PartRequest {
    @NotBlank @Size(max = 50)
    private String partNo;
    @NotBlank @Size(max = 100)
    private String name;
    @Size(max = 200)
    private String specification;
    @NotBlank @Size(max = 20)
    private String unit;
    @NotNull @Min(0) @Max(100000000)
    private Long salePriceCents;
    @NotNull @Min(0) @Max(1000000)
    private Integer minStock;
    private Boolean enabled;
}
