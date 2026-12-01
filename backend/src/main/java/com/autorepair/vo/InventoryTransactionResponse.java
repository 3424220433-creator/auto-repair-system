package com.autorepair.vo;

import com.autorepair.entity.InventoryTransaction;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class InventoryTransactionResponse {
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
    private LocalDateTime createdAt;

    public static InventoryTransactionResponse from(InventoryTransaction t) {
        return new InventoryTransactionResponse(t.getId(), t.getTransactionNo(), t.getPartId(),
                t.getRequisitionItemId(), t.getTransactionType(), t.getChangeQuantity(), t.getBeforeQuantity(),
                t.getAfterQuantity(), t.getOperatorId(), t.getRemark(), t.getCreatedAt());
    }
}
