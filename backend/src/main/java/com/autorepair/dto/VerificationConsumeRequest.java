package com.autorepair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class VerificationConsumeRequest {
    @NotBlank(message = "核销码不能为空")
    @Size(max = 32, message = "核销码长度不能超过 32 位")
    private String code;
}
