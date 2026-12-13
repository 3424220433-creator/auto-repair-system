package com.autorepair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AiPrecheckRequest {
    private Long vehicleId;

    @NotBlank(message = "请填写故障描述")
    @Size(max = 1000, message = "故障描述不能超过1000字")
    private String problemDescription;
}
