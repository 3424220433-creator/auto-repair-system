package com.autorepair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@TableName("settlement")
@EqualsAndHashCode(callSuper = true)
public class Settlement extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String settlementNo;
    private Long orderId;
    private Long laborAmountCents;
    private Long partsAmountCents;
    private Long totalAmountCents;
    private String status;
    private String paymentMethod;
    private LocalDateTime paidAt;
    private Long cashierId;
}
