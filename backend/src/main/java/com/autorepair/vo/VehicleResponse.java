package com.autorepair.vo;

import com.autorepair.entity.Vehicle;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class VehicleResponse {
    private Long id;
    private Long ownerId;
    private String ownerName;
    private String plateNumber;
    private String vin;
    private String brand;
    private String model;
    private Integer modelYear;
    private Integer mileage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static VehicleResponse from(Vehicle v) {
        return new VehicleResponse(v.getId(), v.getOwnerId(), null, v.getPlateNumber(), v.getVin(),
                v.getBrand(), v.getModel(), v.getModelYear(), v.getMileage(),
                v.getCreatedAt(), v.getUpdatedAt());
    }
}
