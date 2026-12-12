package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@TableName("notification_mail")
@EqualsAndHashCode(callSuper = true)
public class NotificationMail extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String bizType;
    private Long bizId;
    private String recipient;
    private String subject;
    private String content;
    private String status;
    private String errorMessage;
    private LocalDateTime sentAt;
}
