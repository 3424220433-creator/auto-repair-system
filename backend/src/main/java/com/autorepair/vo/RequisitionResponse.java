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
    private String orderNo;
    private Long applicantId;
    private String applicantName;
    private String status;
    private String remark;
    private Long issuedBy;
    private String issuedByName;
    private LocalDateTime issuedAt;
    private LocalDateTime createdAt;
    private List<RequisitionItemResponse> items;

    public static RequisitionResponse from(MaterialRequisition r, List<RequisitionItemResponse> items) {
        return new RequisitionResponse(r.getId(), r.getRequisitionNo(), r.getOrderId(), null,
                r.getApplicantId(), null, r.getStatus(), r.getRemark(), r.getIssuedBy(), null,
                r.getIssuedAt(), r.getCreatedAt(), items);
    }
}
