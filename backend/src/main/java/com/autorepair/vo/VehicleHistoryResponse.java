package com.autorepair.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class VehicleHistoryResponse {
    private VehicleResponse vehicle;
    private int totalOrders;
    private long completedOrders;
    private long totalSpentCents;
    private List<WorkOrderResponse> orders;
}
