package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@TableName("inventory_transaction")
@EqualsAndHashCode(callSuper = true)
public class InventoryTransaction extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String transactionNo;
    private Long partId;
    private Long requisitionItemId;
    private String transactionType;
    private Integer changeQuantity;
    private Integer beforeQuantity;
    private Integer afterQuantity;
    private Long operatorId;
    private String remark;
}
