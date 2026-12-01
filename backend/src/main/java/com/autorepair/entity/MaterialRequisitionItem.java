package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("material_requisition_item")
@EqualsAndHashCode(callSuper = true)
public class MaterialRequisitionItem extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long requisitionId;
    private Long partId;
    private Integer requestedQuantity;
    private Integer issuedQuantity;
    private Integer returnedQuantity;
    private Long unitPriceCents;
}
