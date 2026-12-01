package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Data
public class RequisitionItemRequest {
    @NotNull
    private Long partId;
    @NotNull @Min(1) @Max(1000000)
    private Integer quantity;
}
