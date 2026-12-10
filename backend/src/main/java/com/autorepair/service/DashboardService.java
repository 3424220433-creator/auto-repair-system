package com.autorepair.service;

import com.autorepair.enums.WorkOrderStatus;
import com.autorepair.mapper.DashboardMapper;
import com.autorepair.vo.DashboardSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final DashboardMapper dashboardMapper;
    private final DashboardCacheService cacheService;

    public DashboardSummaryResponse summary() {
        DashboardSummaryResponse cached = cacheService.get();
        if (cached != null) {
            return cached;
        }
        DashboardSummaryResponse summary = load();
        cacheService.put(summary);
        return summary;
    }

    DashboardSummaryResponse load() {
        Map<String, Long> orderStatusCounts = new LinkedHashMap<>();
        for (WorkOrderStatus status : WorkOrderStatus.values()) {
            orderStatusCounts.put(status.name(), 0L);
        }
        for (Map<String, Object> row : dashboardMapper.orderStatusCounts()) {
            Object status = row.get("status");
            Object count = row.get("cnt");
            if (status != null && count instanceof Number number) {
                orderStatusCounts.put(status.toString(), number.longValue());
            }
        }
        List<DashboardSummaryResponse.LowStockPart> lowStockParts = dashboardMapper.lowStockParts();
        return new DashboardSummaryResponse(
                orderStatusCounts,
                dashboardMapper.countPendingAppointments(),
                dashboardMapper.monthlyPaidIncome(YearMonth.now() + "%"),
                lowStockParts.size(),
                lowStockParts,
                dashboardMapper.technicianWorkload(),
                LocalDateTime.now());
    }
}
