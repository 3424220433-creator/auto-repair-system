package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.common.BusinessNumbers;
import com.autorepair.common.PageResult;
import com.autorepair.dto.RequisitionCreateRequest;
import com.autorepair.dto.RequisitionItemRequest;
import com.autorepair.dto.RequisitionReturnRequest;
import com.autorepair.dto.ReturnItemRequest;
import com.autorepair.entity.MaterialRequisition;
import com.autorepair.entity.MaterialRequisitionItem;
import com.autorepair.entity.Part;
import com.autorepair.entity.WorkOrder;
import com.autorepair.enums.InventoryTransactionType;
import com.autorepair.enums.RequisitionStatus;
import com.autorepair.enums.WorkOrderStatus;
import com.autorepair.mapper.MaterialRequisitionItemMapper;
import com.autorepair.mapper.MaterialRequisitionMapper;
import com.autorepair.security.LoginUser;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.RequisitionItemResponse;
import com.autorepair.vo.RequisitionResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RequisitionService {
    private final MaterialRequisitionMapper requisitionMapper;
    private final MaterialRequisitionItemMapper itemMapper;
    private final WorkOrderService workOrderService;
    private final PartService partService;
    private final RedisLockService redisLockService;
    private final ReferenceLookupService referenceLookupService;
    private final RealtimeNotificationService realtimeNotificationService;

    public PageResult<RequisitionResponse> list(long page, long size, Long orderId, String status) {
        LoginUser current = SecurityUtils.currentUser();
        QueryWrapper<MaterialRequisition> wrapper = new QueryWrapper<>();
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
        Page<MaterialRequisition> result = requisitionMapper.selectPage(new Page<>(page, size), wrapper);
        List<MaterialRequisition> requisitions = result.getRecords();
        Map<Long, List<MaterialRequisitionItem>> itemsByReqId = Collections.emptyMap();
        if (!requisitions.isEmpty()) {
            List<Long> reqIds = requisitions.stream().map(MaterialRequisition::getId).collect(Collectors.toList());
            itemsByReqId = itemMapper.selectList(new QueryWrapper<MaterialRequisitionItem>()
                            .in("requisition_id", reqIds).orderByAsc("id"))
                    .stream().collect(Collectors.groupingBy(MaterialRequisitionItem::getRequisitionId));
        }
        List<RequisitionResponse> records = referenceLookupService.enrichRequisitions(requisitions, itemsByReqId);
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    public RequisitionResponse get(Long id) {
        MaterialRequisition requisition = requireRequisition(id);
        WorkOrder order = workOrderService.requireOrder(requisition.getOrderId());
        workOrderService.checkReadAccess(order);
        return toResponse(requisition);
    }

    @Transactional
    public RequisitionResponse create(RequisitionCreateRequest request) {
        WorkOrder order = workOrderService.requireOrder(request.getOrderId());
        workOrderService.requireStatus(order, WorkOrderStatus.REPAIRING);
        workOrderService.checkAssignedTechnician(order);
        MaterialRequisition requisition = new MaterialRequisition();
        requisition.setRequisitionNo(BusinessNumbers.next("REQ-"));
        requisition.setOrderId(order.getId());
        requisition.setApplicantId(SecurityUtils.currentUserId());
        requisition.setStatus(RequisitionStatus.PENDING.name());
        requisition.setRemark(request.getRemark());
        requisitionMapper.insert(requisition);
        for (RequisitionItemRequest itemRequest : request.getItems()) {
            Part part = partService.requirePart(itemRequest.getPartId());
            if (!Boolean.TRUE.equals(part.getEnabled())) {
                throw BusinessException.conflict("配件 " + part.getName() + " 已停用");
            }
            MaterialRequisitionItem item = new MaterialRequisitionItem();
            item.setRequisitionId(requisition.getId());
            item.setPartId(part.getId());
            item.setRequestedQuantity(itemRequest.getQuantity());
            item.setIssuedQuantity(0);
            item.setReturnedQuantity(0);
            item.setUnitPriceCents(part.getSalePriceCents());
            itemMapper.insert(item);
        }
        return toResponse(requisition);
    }

    public RequisitionResponse cancel(Long id) {
        MaterialRequisition requisition = requireRequisition(id);
        requireStatus(requisition, RequisitionStatus.PENDING);
        WorkOrder order = workOrderService.requireOrder(requisition.getOrderId());
        workOrderService.checkAssignedTechnician(order);
        requisition.setStatus(RequisitionStatus.CANCELLED.name());
        requisitionMapper.updateById(requisition);
        return toResponse(requisition);
    }

    @Transactional
    public RequisitionResponse issue(Long id) {
        try (RedisLockService.LockHandle ignored = acquireIssueLock(id)) {
            MaterialRequisition requisition = requireRequisition(id);
            requireStatus(requisition, RequisitionStatus.PENDING);
            WorkOrder order = workOrderService.requireOrder(requisition.getOrderId());
            workOrderService.requireStatus(order, WorkOrderStatus.REPAIRING);
            List<MaterialRequisitionItem> items = requireItems(id);
            for (MaterialRequisitionItem item : items) {
                Part before = partService.requirePart(item.getPartId());
                int quantity = item.getRequestedQuantity();
                if (partMapperDeduct(before.getId(), quantity) == 0) {
                    throw BusinessException.conflict("配件 " + before.getName() + " 库存不足或已停用，发料已回滚");
                }
                item.setIssuedQuantity(quantity);
                itemMapper.updateById(item);
                Part after = partService.requirePart(before.getId());
                partService.saveTransaction(before.getId(), item.getId(), InventoryTransactionType.ISSUE,
                        -quantity, before.getStockQuantity(), after.getStockQuantity(),
                        "领料单 " + requisition.getRequisitionNo() + " 发料");
            }
            if (requisitionMapper.markIssued(id, SecurityUtils.currentUserId(), LocalDateTime.now()) == 0) {
                throw BusinessException.conflict("领料单已被处理，不能重复发料");
            }
            realtimeNotificationService.notifyOrderEvent(
                    Arrays.asList(requisition.getApplicantId()),
                    null,
                    "REQUISITION_EVENT",
                    "领料已出库",
                    "领料单 " + requisition.getRequisitionNo() + "（工单 " + order.getOrderNo() + "）已完成发料",
                    order.getId(),
                    order.getOrderNo(),
                    order.getStatus()
            );
            return toResponse(requireRequisition(id));
        }
    }

    @Transactional
    public RequisitionResponse returnParts(Long id, RequisitionReturnRequest request) {
        MaterialRequisition requisition = requireRequisition(id);
        requireStatus(requisition, RequisitionStatus.ISSUED);
        WorkOrder order = workOrderService.requireOrder(requisition.getOrderId());
        workOrderService.requireStatus(order, WorkOrderStatus.REPAIRING);
        for (ReturnItemRequest returnRequest : request.getItems()) {
            MaterialRequisitionItem item = itemMapper.selectById(returnRequest.getRequisitionItemId());
            if (item == null || !id.equals(item.getRequisitionId())) {
                throw BusinessException.badRequest("退料明细与领料单不匹配");
            }
            int returnable = item.getIssuedQuantity() - item.getReturnedQuantity();
            if (returnRequest.getQuantity() > returnable) {
                throw BusinessException.conflict("退料数量超过可退数量");
            }
            Part before = partService.requirePart(item.getPartId());
            if (partServiceIncrease(before.getId(), returnRequest.getQuantity()) == 0) {
                throw BusinessException.conflict("退料入库失败");
            }
            item.setReturnedQuantity(item.getReturnedQuantity() + returnRequest.getQuantity());
            itemMapper.updateById(item);
            Part after = partService.requirePart(before.getId());
            partService.saveTransaction(before.getId(), item.getId(), InventoryTransactionType.RETURN,
                    returnRequest.getQuantity(), before.getStockQuantity(), after.getStockQuantity(),
                    "领料单 " + requisition.getRequisitionNo() + " 退料");
        }
        return toResponse(requisition);
    }

    public MaterialRequisition requireRequisition(Long id) {
        MaterialRequisition requisition = requisitionMapper.selectById(id);
        if (requisition == null) {
            throw BusinessException.notFound("领料单不存在");
        }
        return requisition;
    }

    private int partMapperDeduct(Long partId, int quantity) {
        return partService.deductStock(partId, quantity);
    }

    private int partServiceIncrease(Long partId, int quantity) {
        return partService.increaseStock(partId, quantity);
    }

    private List<MaterialRequisitionItem> requireItems(Long requisitionId) {
        List<MaterialRequisitionItem> items = itemMapper.selectList(new QueryWrapper<MaterialRequisitionItem>()
                .eq("requisition_id", requisitionId).orderByAsc("id"));
        if (items.isEmpty()) {
            throw BusinessException.conflict("领料单没有明细");
        }
        return items;
    }

    private RequisitionResponse toResponse(MaterialRequisition requisition) {
        List<MaterialRequisitionItem> items = itemMapper.selectList(new QueryWrapper<MaterialRequisitionItem>()
                .eq("requisition_id", requisition.getId()).orderByAsc("id"));
        return referenceLookupService.enrichRequisitions(
                List.of(requisition),
                Map.of(requisition.getId(), items)).get(0);
    }

    private void requireStatus(MaterialRequisition requisition, RequisitionStatus expected) {
        if (!expected.name().equals(requisition.getStatus())) {
            throw BusinessException.conflict("领料单当前状态为 " + requisition.getStatus() + "，不能执行该操作");
        }
    }

    private RequisitionStatus parseStatus(String status) {
        try {
            return RequisitionStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw BusinessException.badRequest("无效的领料单状态");
        }
    }

    private RedisLockService.LockHandle acquireIssueLock(Long id) {
        RedisLockService.LockHandle handle = redisLockService.tryLock(
                "lock:requisition:issue:" + id, Duration.ofSeconds(10));
        if (handle == null) {
            throw BusinessException.conflict("该领料单正在发料处理中，请稍后重试");
        }
        return handle;
    }
}
