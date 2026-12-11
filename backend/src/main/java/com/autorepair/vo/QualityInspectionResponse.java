package com.autorepair.vo;

import com.autorepair.entity.QualityInspection;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class QualityInspectionResponse {
    private Long id;
    private Long orderId;
    private String orderNo;
    private Long inspectorId;
    private String inspectorName;
    private String result;
    private String remark;
    private LocalDateTime createdAt;

    public static QualityInspectionResponse from(QualityInspection q) {
        return new QualityInspectionResponse(q.getId(), q.getOrderId(), null,
                q.getInspectorId(), null, q.getResult(), q.getRemark(), q.getCreatedAt());
    }
}
