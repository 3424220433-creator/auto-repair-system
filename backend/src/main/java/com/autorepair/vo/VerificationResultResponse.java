package com.autorepair.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class VerificationResultResponse {
    private String code;
    private String bizType;
    private Long bizId;
    private String appointmentNo;
    private String appointmentStatus;
    private LocalDateTime consumedAt;
}
