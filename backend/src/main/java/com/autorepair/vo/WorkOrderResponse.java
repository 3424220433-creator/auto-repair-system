package com.autorepair.vo;

import com.autorepair.entity.WorkOrder;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class WorkOrderResponse {
    private Long id;
    private String orderNo;
    private Long appointmentId;
    private Long ownerId;
    private Long vehicleId;
    private Long advisorId;
    private Long technicianId;
    private String status;
    private String problemDescription;
    private String inspectionResult;
    private Long quoteTotalCents;
    private Long actualTotalCents;
    private LocalDateTime quoteConfirmedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static WorkOrderResponse from(WorkOrder o) {
        return new WorkOrderResponse(o.getId(), o.getOrderNo(), o.getAppointmentId(), o.getOwnerId(),
                o.getVehicleId(), o.getAdvisorId(), o.getTechnicianId(), o.getStatus(), o.getProblemDescription(),
                o.getInspectionResult(), o.getQuoteTotalCents(), o.getActualTotalCents(), o.getQuoteConfirmedAt(),
                o.getCreatedAt(), o.getUpdatedAt());
    }
}
