package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Data
public class StockInRequest {
    @NotNull @Min(1) @Max(1000000)
    private Integer quantity;
    @Size(max = 500)
    private String remark;
}
