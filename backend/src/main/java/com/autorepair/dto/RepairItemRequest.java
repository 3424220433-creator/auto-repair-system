package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Data
public class RepairItemRequest {
    @NotBlank @Size(max = 100)
    private String itemName;
    @Size(max = 500)
    private String description;
    @NotNull @Min(1) @Max(100000)
    private Integer quantity;
    @NotNull @Min(0) @Max(100000000)
    private Long unitPriceCents;
}
