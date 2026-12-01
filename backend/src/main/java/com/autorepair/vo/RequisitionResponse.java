package com.autorepair.vo;

import com.autorepair.entity.MaterialRequisition;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
public class RequisitionResponse {
    private Long id;
    private String requisitionNo;
    private Long orderId;
    private Long applicantId;
    private String status;
    private String remark;
    private Long issuedBy;
    private LocalDateTime issuedAt;
    private LocalDateTime createdAt;
    private List<RequisitionItemResponse> items;

    public static RequisitionResponse from(MaterialRequisition r, List<RequisitionItemResponse> items) {
        return new RequisitionResponse(r.getId(), r.getRequisitionNo(), r.getOrderId(), r.getApplicantId(),
                r.getStatus(), r.getRemark(), r.getIssuedBy(), r.getIssuedAt(), r.getCreatedAt(), items);
    }
}
