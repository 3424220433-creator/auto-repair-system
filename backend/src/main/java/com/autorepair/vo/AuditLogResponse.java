package com.autorepair.vo;

import com.autorepair.entity.SysAuditLog;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class AuditLogResponse {
    private Long id;
    private Long operatorId;
    private String operatorUsername;
    private String module;
    private String action;
    private String httpMethod;
    private String requestUri;
    private String clientIp;
    private Boolean success;
    private String errorMessage;
    private Long durationMs;
    private LocalDateTime createdAt;

    public static AuditLogResponse from(SysAuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getOperatorId(),
                log.getOperatorUsername(),
                log.getModule(),
                log.getAction(),
                log.getHttpMethod(),
                log.getRequestUri(),
                log.getClientIp(),
                log.getSuccess(),
                log.getErrorMessage(),
                log.getDurationMs(),
                log.getCreatedAt()
        );
    }
}
