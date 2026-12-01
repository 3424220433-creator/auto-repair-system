package com.autorepair.vo;

import com.autorepair.entity.Appointment;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class AppointmentResponse {
    private Long id;
    private String appointmentNo;
    private Long ownerId;
    private Long vehicleId;
    private LocalDateTime expectedTime;
    private String problemDescription;
    private String status;
    private String rejectReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AppointmentResponse from(Appointment a) {
        return new AppointmentResponse(a.getId(), a.getAppointmentNo(), a.getOwnerId(), a.getVehicleId(),
                a.getExpectedTime(), a.getProblemDescription(), a.getStatus(), a.getRejectReason(),
                a.getCreatedAt(), a.getUpdatedAt());
    }
}
