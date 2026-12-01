package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@TableName("repair_order")
@EqualsAndHashCode(callSuper = true)
public class WorkOrder extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long appointmentId;
    private Long ownerId;
    private Long vehicleId;
    private Long advisorId;
    private Long technicianId;
    private String status;
    private String problemDescription;
    private String inspectionResult;
    private Long quoteTotalCents;
    private Long actualTotalCents;
    private LocalDateTime quoteConfirmedAt;
    @Version
    private Integer version;
}
