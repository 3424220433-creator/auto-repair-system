package com.autorepair.vo;

import com.autorepair.entity.MaterialRequisitionItem;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RequisitionItemResponse {
    private Long id;
    private Long requisitionId;
    private Long partId;
    private String partNo;
    private String partName;
    private String partUnit;
    private Integer requestedQuantity;
    private Integer issuedQuantity;
    private Integer returnedQuantity;
    private Long unitPriceCents;

    public static RequisitionItemResponse from(MaterialRequisitionItem item) {
        return new RequisitionItemResponse(item.getId(), item.getRequisitionId(), item.getPartId(),
                null, null, null, item.getRequestedQuantity(), item.getIssuedQuantity(),
                item.getReturnedQuantity(), item.getUnitPriceCents());
    }
}
