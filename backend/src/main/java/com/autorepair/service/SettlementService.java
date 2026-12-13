package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.common.BusinessNumbers;
import com.autorepair.common.PageResult;
import com.autorepair.dto.PaymentRequest;
import com.autorepair.dto.SettlementCreateRequest;
import com.autorepair.entity.RepairItem;
import com.autorepair.entity.Settlement;
import com.autorepair.entity.WorkOrder;
import com.autorepair.enums.SettlementStatus;
import com.autorepair.enums.WorkOrderStatus;
import com.autorepair.mapper.MaterialRequisitionItemMapper;
import com.autorepair.mapper.RepairItemMapper;
import com.autorepair.mapper.SettlementMapper;
import com.autorepair.mapper.WorkOrderMapper;
import com.autorepair.security.LoginUser;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.SettlementResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SettlementService {
    private final SettlementMapper settlementMapper;
    private final RepairItemMapper repairItemMapper;
    private final MaterialRequisitionItemMapper requisitionItemMapper;
    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderService workOrderService;
    private final RedisLockService redisLockService;
    private final ReferenceLookupService referenceLookupService;
    private final RealtimeNotificationService realtimeNotificationService;

    public PageResult<SettlementResponse> list(long page, long size, Long orderId, String status) {
        LoginUser current = SecurityUtils.currentUser();
        QueryWrapper<Settlement> wrapper = new QueryWrapper<>();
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
        if (StringUtils.hasText(status)) {
            wrapper.eq("status", parseStatus(status));
        }
        wrapper.orderByDesc("id");
        Page<Settlement> result = settlementMapper.selectPage(new Page<>(page, size), wrapper);
        List<SettlementResponse> records = referenceLookupService.enrichSettlements(result.getRecords());
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    public SettlementResponse get(Long id) {
        Settlement settlement = requireSettlement(id);
        WorkOrder order = workOrderService.requireOrder(settlement.getOrderId());
        workOrderService.checkReadAccess(order);
        return referenceLookupService.enrichSettlement(settlement);
    }

    @Transactional
    public SettlementResponse create(SettlementCreateRequest request) {
        WorkOrder order = workOrderService.requireOrder(request.getOrderId());
        workOrderService.requireStatus(order, WorkOrderStatus.SETTLEMENT_PENDING);
        Settlement existing = settlementMapper.selectOne(new QueryWrapper<Settlement>().eq("order_id", order.getId()));
        if (existing != null) {
            throw BusinessException.conflict("该工单已生成结算单");
        }
        long labor = repairItemMapper.selectList(new QueryWrapper<RepairItem>().eq("order_id", order.getId()))
                .stream().mapToLong(RepairItem::getAmountCents).sum();
        Long partsValue = requisitionItemMapper.calculateNetPartsAmount(order.getId());
        long parts = partsValue == null ? 0L : partsValue;
        Settlement settlement = new Settlement();
        settlement.setSettlementNo(BusinessNumbers.next("SET-"));
        settlement.setOrderId(order.getId());
        settlement.setLaborAmountCents(labor);
        settlement.setPartsAmountCents(parts);
        settlement.setTotalAmountCents(labor + parts);
        settlement.setStatus(SettlementStatus.UNPAID.name());
        settlement.setCashierId(SecurityUtils.currentUserId());
        settlementMapper.insert(settlement);
        order.setActualTotalCents(settlement.getTotalAmountCents());
        if (workOrderMapper.updateById(order) == 0) {
            throw BusinessException.conflict("工单已被其他操作修改");
        }
        realtimeNotificationService.notifyOrderEvent(
                Arrays.asList(order.getOwnerId(), order.getAdvisorId()),
                null,
                "SETTLEMENT_EVENT",
                "结算单已生成",
                "工单 " + order.getOrderNo() + " 已生成结算单 " + settlement.getSettlementNo(),
                order.getId(),
                order.getOrderNo(),
                order.getStatus()
        );
        return referenceLookupService.enrichSettlement(settlement);
    }

    @Transactional
    public SettlementResponse pay(Long id, PaymentRequest request) {
        try (RedisLockService.LockHandle ignored = acquirePayLock(id)) {
            Settlement settlement = requireSettlement(id);
            if (!SettlementStatus.UNPAID.name().equals(settlement.getStatus())) {
                throw BusinessException.conflict("结算单已收款，不能重复支付");
            }
            WorkOrder order = workOrderService.requireOrder(settlement.getOrderId());
            workOrderService.requireStatus(order, WorkOrderStatus.SETTLEMENT_PENDING);
            settlement.setStatus(SettlementStatus.PAID.name());
            settlement.setPaymentMethod(request.getPaymentMethod());
            settlement.setPaidAt(LocalDateTime.now());
            settlementMapper.updateById(settlement);
            workOrderService.transition(order, WorkOrderStatus.PENDING_DELIVERY, "PAY",
                    "结算单 " + settlement.getSettlementNo() + " 已收款，支付方式：" + request.getPaymentMethod());
            realtimeNotificationService.notifyOrderEvent(
                    Arrays.asList(order.getAdvisorId(), order.getOwnerId()),
                    null,
                    "SETTLEMENT_EVENT",
                    "结算单已收款",
                    "工单 " + order.getOrderNo() + " 已完成收款，等待服务顾问交车",
                    order.getId(),
                    order.getOrderNo(),
                    order.getStatus()
            );
            return referenceLookupService.enrichSettlement(settlement);
        }
    }

    public Settlement requireSettlement(Long id) {
        Settlement settlement = settlementMapper.selectById(id);
        if (settlement == null) {
            throw BusinessException.notFound("结算单不存在");
        }
        return settlement;
    }

    private SettlementStatus parseStatus(String status) {
        try {
            return SettlementStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw BusinessException.badRequest("无效的结算状态");
        }
    }

    private RedisLockService.LockHandle acquirePayLock(Long id) {
        RedisLockService.LockHandle handle = redisLockService.tryLock(
                "lock:settlement:pay:" + id, Duration.ofSeconds(10));
        if (handle == null) {
            throw BusinessException.conflict("该结算单正在收款处理中，请稍后重试");
        }
        return handle;
    }
}
