package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("sys_audit_log")
@EqualsAndHashCode(callSuper = true)
public class SysAuditLog extends BaseEntity {
    @TableId(type = IdType.AUTO)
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
}
