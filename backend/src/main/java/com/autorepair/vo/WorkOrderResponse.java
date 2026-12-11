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
    private String ownerName;
    private Long vehicleId;
    private String plateNumber;
    private String vehicleModel;
    private Long advisorId;
    private String advisorName;
    private Long technicianId;
    private String technicianName;
    private String status;
    private String problemDescription;
    private String inspectionResult;
    private Long quoteTotalCents;
    private Long actualTotalCents;
    private LocalDateTime quoteConfirmedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static WorkOrderResponse from(WorkOrder o) {
        return new WorkOrderResponse(o.getId(), o.getOrderNo(), o.getAppointmentId(),
                o.getOwnerId(), null, o.getVehicleId(), null, null,
                o.getAdvisorId(), null, o.getTechnicianId(), null,
                o.getStatus(), o.getProblemDescription(), o.getInspectionResult(),
                o.getQuoteTotalCents(), o.getActualTotalCents(), o.getQuoteConfirmedAt(),
                o.getCreatedAt(), o.getUpdatedAt());
    }
}
