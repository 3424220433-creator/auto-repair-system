package com.autorepair.vo;

import com.autorepair.entity.WorkOrderLog;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class WorkOrderLogResponse {
    private Long id;
    private Long orderId;
    private String fromStatus;
    private String toStatus;
    private Long operatorId;
    private String operatorName;
    private String action;
    private String remark;
    private LocalDateTime createdAt;

    public static WorkOrderLogResponse from(WorkOrderLog log) {
        return new WorkOrderLogResponse(log.getId(), log.getOrderId(), log.getFromStatus(), log.getToStatus(),
                log.getOperatorId(), null, log.getAction(), log.getRemark(), log.getCreatedAt());
    }
}
