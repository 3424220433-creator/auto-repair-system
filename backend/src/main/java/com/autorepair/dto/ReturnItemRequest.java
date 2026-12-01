package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Data
public class ReturnItemRequest {
    @NotNull
    private Long requisitionItemId;
    @NotNull @Min(1) @Max(1000000)
    private Integer quantity;
}
