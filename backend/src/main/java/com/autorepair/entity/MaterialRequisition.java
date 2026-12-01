package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@TableName("material_requisition")
@EqualsAndHashCode(callSuper = true)
public class MaterialRequisition extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String requisitionNo;
    private Long orderId;
    private Long applicantId;
    private String status;
    private String remark;
    private Long issuedBy;
    private LocalDateTime issuedAt;
}
