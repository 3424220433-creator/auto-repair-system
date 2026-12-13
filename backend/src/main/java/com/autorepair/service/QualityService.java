package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.common.PageResult;
import com.autorepair.dto.QualityInspectionRequest;
import com.autorepair.entity.QualityInspection;
import com.autorepair.entity.WorkOrder;
import com.autorepair.enums.QualityResult;
import com.autorepair.enums.WorkOrderStatus;
import com.autorepair.mapper.QualityInspectionMapper;
import com.autorepair.security.LoginUser;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.QualityInspectionResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QualityService {
    private final QualityInspectionMapper qualityMapper;
    private final WorkOrderService workOrderService;
    private final ReferenceLookupService referenceLookupService;
    private final RealtimeNotificationService realtimeNotificationService;

    public PageResult<QualityInspectionResponse> list(long page, long size, Long orderId) {
        LoginUser current = SecurityUtils.currentUser();
        QueryWrapper<QualityInspection> wrapper = new QueryWrapper<>();
        if (orderId != null) {
            WorkOrder order = workOrderService.requireOrder(orderId);
            workOrderService.checkReadAccess(order);
            wrapper.eq("order_id", orderId);
        } else {
            List<Long> visibleOrderIds = workOrderService.visibleOrderIds(current);
            if (visibleOrderIds != null) {
                if (visibleOrderIds.isEmpty()) {
                    wrapper.apply("1 = 0");
                } else {
                    wrapper.in("order_id", visibleOrderIds);
                }
            }
        }
        wrapper.orderByDesc("id");
        Page<QualityInspection> result = qualityMapper.selectPage(new Page<>(page, size), wrapper);
        List<QualityInspectionResponse> records = referenceLookupService.enrichQualityInspections(result.getRecords());
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    @Transactional
    public QualityInspectionResponse inspect(QualityInspectionRequest request) {
        WorkOrder order = workOrderService.requireOrder(request.getOrderId());
        workOrderService.requireStatus(order, WorkOrderStatus.QUALITY_PENDING);
        QualityInspection inspection = new QualityInspection();
        inspection.setOrderId(order.getId());
        inspection.setInspectorId(SecurityUtils.currentUserId());
        inspection.setResult(request.getResult().name());
        inspection.setRemark(request.getRemark());
        qualityMapper.insert(inspection);
        if (request.getResult() == QualityResult.PASSED) {
            workOrderService.transition(order, WorkOrderStatus.SETTLEMENT_PENDING,
                    "QUALITY_PASSED", request.getRemark());
            realtimeNotificationService.notifyOrderEvent(
                    Arrays.asList(order.getAdvisorId(), order.getTechnicianId(), order.getOwnerId()),
                    Arrays.asList("CASHIER"),
                    "QUALITY_EVENT",
                    "质检已通过",
                    "工单 " + order.getOrderNo() + " 质检通过，进入待结算",
                    order.getId(),
                    order.getOrderNo(),
                    order.getStatus()
            );
        } else {
            workOrderService.transition(order, WorkOrderStatus.REPAIRING,
                    "QUALITY_FAILED", request.getRemark());
            realtimeNotificationService.notifyOrderEvent(
                    Arrays.asList(order.getAdvisorId(), order.getTechnicianId()),
                    null,
                    "QUALITY_EVENT",
                    "质检未通过",
                    "工单 " + order.getOrderNo() + " 质检驳回：" + request.getRemark(),
                    order.getId(),
                    order.getOrderNo(),
                    order.getStatus()
            );
        }
        return referenceLookupService.enrichQualityInspection(inspection);
    }
}
