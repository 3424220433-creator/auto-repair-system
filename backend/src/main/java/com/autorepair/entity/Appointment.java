package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@TableName("appointment")
@EqualsAndHashCode(callSuper = true)
public class Appointment extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String appointmentNo;
    private Long ownerId;
    private Long vehicleId;
    private LocalDateTime expectedTime;
    private String problemDescription;
    private String status;
    private String rejectReason;
}
