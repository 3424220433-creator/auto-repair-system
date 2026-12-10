package com.autorepair.mapper;

import com.autorepair.vo.DashboardSummaryResponse;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface DashboardMapper {
    @Select("SELECT status, COUNT(*) AS cnt FROM repair_order GROUP BY status")
    List<Map<String, Object>> orderStatusCounts();

    @Select("SELECT COUNT(*) FROM appointment WHERE status = 'PENDING'")
    long countPendingAppointments();

    @Select("SELECT COALESCE(SUM(total_amount_cents), 0) FROM settlement " +
            "WHERE status = 'PAID' AND paid_at LIKE #{monthPrefix}")
    long monthlyPaidIncome(@Param("monthPrefix") String monthPrefix);

    @Select("SELECT id, part_no, name, stock_quantity, min_stock FROM part " +
            "WHERE enabled = 1 AND stock_quantity <= min_stock " +
            "ORDER BY (min_stock - stock_quantity) DESC, id")
    List<DashboardSummaryResponse.LowStockPart> lowStockParts();

    @Select("SELECT u.id AS technician_id, u.real_name AS technician_name, " +
            "COUNT(r.id) AS total_count, " +
            "COALESCE(SUM(CASE WHEN r.status NOT IN ('DELIVERED', 'CANCELLED') THEN 1 ELSE 0 END), 0) AS active_count " +
            "FROM sys_user u " +
            "JOIN sys_user_role ur ON ur.user_id = u.id " +
            "JOIN sys_role role ON role.id = ur.role_id " +
            "LEFT JOIN repair_order r ON r.technician_id = u.id " +
            "WHERE role.code = 'TECHNICIAN' AND u.deleted = 0 AND u.enabled = 1 " +
            "GROUP BY u.id, u.real_name ORDER BY active_count DESC, u.id")
    List<DashboardSummaryResponse.TechnicianWorkload> technicianWorkload();
}
