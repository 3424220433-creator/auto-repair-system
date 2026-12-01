package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

@Data
public class SettlementCreateRequest {
    @NotNull
    private Long orderId;
}
