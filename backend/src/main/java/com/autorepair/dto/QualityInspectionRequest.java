package com.autorepair.dto;

import com.autorepair.enums.QualityResult;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Data
public class QualityInspectionRequest {
    @NotNull
    private Long orderId;
    @NotNull
    private QualityResult result;
    @NotBlank @Size(max = 1000)
    private String remark;
}
