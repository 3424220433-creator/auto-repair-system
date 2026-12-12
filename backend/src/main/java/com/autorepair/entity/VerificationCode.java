package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@TableName("verification_code")
@EqualsAndHashCode(callSuper = true)
public class VerificationCode extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String bizType;
    private Long bizId;
    private String code;
    private String status;
    private LocalDateTime expireAt;
    private LocalDateTime usedAt;
    private Long usedBy;
}
