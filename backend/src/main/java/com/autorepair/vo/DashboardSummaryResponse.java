package com.autorepair.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryResponse {
    private Map<String, Long> orderStatusCounts;
    private long pendingAppointments;
    private long monthlySettlementIncomeCents;
    private long lowStockCount;
    private List<LowStockPart> lowStockParts;
    private List<TechnicianWorkload> technicianWorkload;
    private LocalDateTime generatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LowStockPart {
        private Long id;
        private String partNo;
        private String name;
        private Integer stockQuantity;
        private Integer minStock;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TechnicianWorkload {
        private Long technicianId;
        private String technicianName;
        private Long activeCount;
        private Long totalCount;
    }
}
