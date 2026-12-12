package com.autorepair.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class VerificationCodeResponse {
    private String code;
    private String bizType;
    private Long bizId;
    private String status;
    private LocalDateTime expireAt;
    private String qrContent;
    private String qrImageBase64;
}
