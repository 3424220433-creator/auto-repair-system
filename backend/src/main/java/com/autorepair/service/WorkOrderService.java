package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.common.BusinessNumbers;
import com.autorepair.common.PageResult;
import com.autorepair.dto.AssignTechnicianRequest;
import com.autorepair.dto.QuoteRequest;
import com.autorepair.dto.ReasonRequest;
import com.autorepair.dto.RepairItemRequest;
import com.autorepair.dto.WorkOrderCreateRequest;
import com.autorepair.dto.WorkOrderUpdateRequest;
import com.autorepair.entity.Appointment;
import com.autorepair.entity.MaterialRequisition;
import com.autorepair.entity.RepairItem;
import com.autorepair.entity.Role;
import com.autorepair.entity.Settlement;
import com.autorepair.entity.User;
import com.autorepair.entity.Vehicle;
import com.autorepair.entity.WorkOrder;
import com.autorepair.entity.WorkOrderLog;
import com.autorepair.enums.AppointmentStatus;
import com.autorepair.enums.RequisitionStatus;
import com.autorepair.enums.SettlementStatus;
import com.autorepair.enums.WorkOrderStatus;
import com.autorepair.mapper.MaterialRequisitionMapper;
import com.autorepair.mapper.RepairItemMapper;
import com.autorepair.mapper.RoleMapper;
import com.autorepair.mapper.SettlementMapper;
import com.autorepair.mapper.UserMapper;
import com.autorepair.mapper.WorkOrderLogMapper;
import com.autorepair.mapper.WorkOrderMapper;
import com.autorepair.security.LoginUser;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.RepairItemResponse;
import com.autorepair.vo.WorkOrderLogResponse;
import com.autorepair.vo.WorkOrderResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WorkOrderService {
    private final WorkOrderMapper workOrderMapper;
    private final RepairItemMapper repairItemMapper;
    private final WorkOrderLogMapper workOrderLogMapper;
    private final MaterialRequisitionMapper requisitionMapper;
    private final SettlementMapper settlementMapper;
    private final VehicleService vehicleService;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final ReferenceLookupService referenceLookupService;
    private final RealtimeNotificationService realtimeNotificationService;
    private final DashboardCacheService dashboardCacheService;

    public PageResult<WorkOrderResponse> list(long page, long size, String status, String keyword) {
        LoginUser current = SecurityUtils.currentUser();
        QueryWrapper<WorkOrder> wrapper = new QueryWrapper<>();
        applyDataScope(wrapper, current);
        if (StringUtils.hasText(status)) {
            wrapper.eq("status", parseStatus(status));
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like("order_no", keyword);
        }
        wrapper.orderByDesc("id");
        Page<WorkOrder> result = workOrderMapper.selectPage(new Page<>(page, size), wrapper);
        List<WorkOrderResponse> records = referenceLookupService.enrichWorkOrders(result.getRecords());
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    public WorkOrderResponse get(Long id) {
        WorkOrder order = requireOrder(id);
        checkReadAccess(order);
        return referenceLookupService.enrichWorkOrder(order);
    }

    public List<RepairItemResponse> getItems(Long orderId) {
        WorkOrder order = requireOrder(orderId);
        checkReadAccess(order);
        return repairItemMapper.selectList(new QueryWrapper<RepairItem>().eq("order_id", orderId).orderByAsc("id"))
                .stream().map(RepairItemResponse::from).collect(Collectors.toList());
    }

    public List<WorkOrderLogResponse> getLogs(Long orderId) {
        WorkOrder order = requireOrder(orderId);
        checkReadAccess(order);
        List<WorkOrderLog> logs = workOrderLogMapper.selectList(new QueryWrapper<WorkOrderLog>()
                .eq("order_id", orderId).orderByAsc("id"));
        return referenceLookupService.enrichWorkOrderLogs(logs);
    }

    @Transactional
    public WorkOrderResponse create(WorkOrderCreateRequest request) {
        Vehicle vehicle = vehicleService.requireVehicle(request.getVehicleId());
        if (request.getTechnicianId() != null) {
            requireTechnician(request.getTechnicianId());
        }
        WorkOrder order = initializeOrder(vehicle, request.getProblemDescription(), request.getTechnicianId());
        workOrderMapper.insert(order);
        saveLog(order.getId(), null, order.getStatus(), "CREATE", "现场送修创建工单");
        dashboardCacheService.evict();
        return referenceLookupService.enrichWorkOrder(order);
    }

    @Transactional
    public WorkOrderResponse createFromAppointment(Appointment appointment) {
        Vehicle vehicle = vehicleService.requireVehicle(appointment.getVehicleId());
        WorkOrder order = initializeOrder(vehicle, appointment.getProblemDescription(), null);
        order.setAppointmentId(appointment.getId());
        workOrderMapper.insert(order);
        saveLog(order.getId(), null, order.getStatus(), "CREATE_FROM_APPOINTMENT",
                "由预约 " + appointment.getAppointmentNo() + " 生成");
        dashboardCacheService.evict();
        return referenceLookupService.enrichWorkOrder(order);
    }

    public WorkOrderResponse update(Long id, WorkOrderUpdateRequest request) {
        WorkOrder order = requireOrder(id);
        requireStatus(order, WorkOrderStatus.PENDING_RECEPTION);
        order.setProblemDescription(request.getProblemDescription());
        if (workOrderMapper.updateById(order) == 0) {
            throw BusinessException.conflict("工单已被其他操作修改");
        }
        dashboardCacheService.evict();
        realtimeNotificationService.notifyOrderEvent(
                Arrays.asList(order.getTechnicianId()),
                null,
                "WORK_ORDER_EVENT",
                "新工单已指派",
                "工单 " + order.getOrderNo() + " 已指派给您处理",
                order.getId(),
                order.getOrderNo(),
                order.getStatus()
        );
        return referenceLookupService.enrichWorkOrder(order);
    }

    public void delete(Long id) {
        WorkOrder order = requireOrder(id);
        requireStatus(order, WorkOrderStatus.PENDING_RECEPTION);
        if (order.getAppointmentId() != null) {
            throw BusinessException.conflict("预约生成的工单不能直接删除");
        }
        workOrderLogMapper.delete(new QueryWrapper<WorkOrderLog>().eq("order_id", id));
        workOrderMapper.deleteById(id);
        dashboardCacheService.evict();
    }

    @Transactional
    public WorkOrderResponse reception(Long id) {
        WorkOrder order = requireOrder(id);
        requireStatus(order, WorkOrderStatus.PENDING_RECEPTION);
        transition(order, WorkOrderStatus.INSPECTING, "RECEPTION", "服务顾问确认接车，开始检测");
        return referenceLookupService.enrichWorkOrder(order);
    }

    public WorkOrderResponse assignTechnician(Long id, AssignTechnicianRequest request) {
        WorkOrder order = requireOrder(id);
        if (!(order.getStatus().equals(WorkOrderStatus.PENDING_RECEPTION.name())
                || order.getStatus().equals(WorkOrderStatus.INSPECTING.name())
                || order.getStatus().equals(WorkOrderStatus.QUOTE_PENDING.name()))) {
            throw BusinessException.conflict("当前状态不能指派技师");
        }
        requireTechnician(request.getTechnicianId());
        order.setTechnicianId(request.getTechnicianId());
        if (workOrderMapper.updateById(order) == 0) {
            throw BusinessException.conflict("工单已被其他操作修改");
        }
        dashboardCacheService.evict();
        realtimeNotificationService.notifyOrderEvent(
                Arrays.asList(order.getTechnicianId()),
                null,
                "WORK_ORDER_EVENT",
                "新工单已指派",
                "工单 " + order.getOrderNo() + " 已指派给您处理",
                order.getId(),
                order.getOrderNo(),
                order.getStatus()
        );
        return referenceLookupService.enrichWorkOrder(order);
    }

    @Transactional
    public WorkOrderResponse submitQuote(Long id, QuoteRequest request) {
        WorkOrder order = requireOrder(id);
        requireStatus(order, WorkOrderStatus.INSPECTING);
        if (order.getTechnicianId() == null) {
            throw BusinessException.conflict("提交报价前必须指派技师");
        }
        repairItemMapper.delete(new QueryWrapper<RepairItem>().eq("order_id", id));
        long total = 0L;
        for (RepairItemRequest itemRequest : request.getItems()) {
            long amount = itemRequest.getQuantity() * itemRequest.getUnitPriceCents();
            RepairItem item = new RepairItem();
            item.setOrderId(id);
            item.setItemName(itemRequest.getItemName());
            item.setDescription(itemRequest.getDescription());
            item.setQuantity(itemRequest.getQuantity());
            item.setUnitPriceCents(itemRequest.getUnitPriceCents());
            item.setAmountCents(amount);
            repairItemMapper.insert(item);
            total += amount;
        }
        order.setInspectionResult(request.getInspectionResult());
        order.setQuoteTotalCents(total);
        transition(order, WorkOrderStatus.QUOTE_PENDING, "SUBMIT_QUOTE", "报价合计（分）：" + total);
        realtimeNotificationService.notifyOrderEvent(
                Arrays.asList(order.getOwnerId()),
                null,
                "WORK_ORDER_EVENT",
                "检测报价待确认",
                "工单 " + order.getOrderNo() + " 已提交维修报价，请及时确认",
                order.getId(),
                order.getOrderNo(),
                order.getStatus()
        );
        return referenceLookupService.enrichWorkOrder(order);
    }

    @Transactional
    public WorkOrderResponse confirmQuote(Long id) {
        WorkOrder order = requireOrder(id);
        checkOwner(order);
        requireStatus(order, WorkOrderStatus.QUOTE_PENDING);
        order.setQuoteConfirmedAt(LocalDateTime.now());
        transition(order, WorkOrderStatus.REPAIRING, "CONFIRM_QUOTE", "车主确认报价");
        realtimeNotificationService.notifyOrderEvent(
                Arrays.asList(order.getAdvisorId(), order.getTechnicianId()),
                null,
                "WORK_ORDER_EVENT",
                "车主已确认报价",
                "工单 " + order.getOrderNo() + " 报价已确认，进入维修阶段",
                order.getId(),
                order.getOrderNo(),
                order.getStatus()
        );
        return referenceLookupService.enrichWorkOrder(order);
    }

    @Transactional
    public WorkOrderResponse rejectQuote(Long id, ReasonRequest request) {
        WorkOrder order = requireOrder(id);
        checkOwner(order);
        requireStatus(order, WorkOrderStatus.QUOTE_PENDING);
        transition(order, WorkOrderStatus.INSPECTING, "REJECT_QUOTE", request.getReason());
        realtimeNotificationService.notifyOrderEvent(
                Arrays.asList(order.getAdvisorId(), order.getTechnicianId()),
                null,
                "WORK_ORDER_EVENT",
                "车主驳回报价",
                "工单 " + order.getOrderNo() + " 报价被驳回：" + request.getReason(),
                order.getId(),
                order.getOrderNo(),
                order.getStatus()
        );
        return referenceLookupService.enrichWorkOrder(order);
    }

    @Transactional
    public WorkOrderResponse addRepairNote(Long id, ReasonRequest request) {
        WorkOrder order = requireOrder(id);
        requireStatus(order, WorkOrderStatus.REPAIRING);
        checkAssignedTechnician(order);
        if (workOrderMapper.updateById(order) == 0) {
            throw BusinessException.conflict("工单已被其他操作修改");
        }
        saveLog(id, order.getStatus(), order.getStatus(), "REPAIR_NOTE", request.getReason());
        return referenceLookupService.enrichWorkOrder(order);
    }

    @Transactional
    public WorkOrderResponse submitQuality(Long id) {
        WorkOrder order = requireOrder(id);
        requireStatus(order, WorkOrderStatus.REPAIRING);
        checkAssignedTechnician(order);
        Long pending = requisitionMapper.selectCount(new QueryWrapper<MaterialRequisition>()
                .eq("order_id", id).eq("status", RequisitionStatus.PENDING.name()));
        if (pending > 0) {
            throw BusinessException.conflict("仍有待发料领料单，不能提交质检");
        }
        transition(order, WorkOrderStatus.QUALITY_PENDING, "SUBMIT_QUALITY", "技师完成维修并提交质检");
        realtimeNotificationService.notifyOrderEvent(
                Arrays.asList(order.getAdvisorId()),
                Arrays.asList("INSPECTOR"),
                "WORK_ORDER_EVENT",
                "工单待质检",
                "工单 " + order.getOrderNo() + " 已提交质检，请安排检验",
                order.getId(),
                order.getOrderNo(),
                order.getStatus()
        );
        return referenceLookupService.enrichWorkOrder(order);
    }

    @Transactional
    public WorkOrderResponse deliver(Long id) {
        WorkOrder order = requireOrder(id);
        requireStatus(order, WorkOrderStatus.PENDING_DELIVERY);
        Settlement settlement = settlementMapper.selectOne(new QueryWrapper<Settlement>().eq("order_id", id));
        if (settlement == null || !SettlementStatus.PAID.name().equals(settlement.getStatus())) {
            throw BusinessException.conflict("结算单未收款，不能交车");
        }
        transition(order, WorkOrderStatus.DELIVERED, "DELIVER", "车辆交付车主，工单完成");
        realtimeNotificationService.notifyOrderEvent(
                Arrays.asList(order.getOwnerId()),
                null,
                "WORK_ORDER_EVENT",
                "车辆已交付",
                "工单 " + order.getOrderNo() + " 已完成交车，感谢您的光临",
                order.getId(),
                order.getOrderNo(),
                order.getStatus()
        );
        return referenceLookupService.enrichWorkOrder(order);
    }

    public WorkOrder requireOrder(Long id) {
        WorkOrder order = workOrderMapper.selectById(id);
        if (order == null) {
            throw BusinessException.notFound("维修工单不存在");
        }
        return order;
    }

    public void checkReadAccess(WorkOrder order) {
        LoginUser current = SecurityUtils.currentUser();
        if (current.hasAnyRole("ADMIN", "ADVISOR", "INSPECTOR", "CASHIER", "PARTS_MANAGER")) {
            return;
        }
        boolean ownerRole = current.hasRole("OWNER");
        boolean technicianRole = current.hasRole("TECHNICIAN");
        if (!ownerRole && !technicianRole) {
            return;
        }
        boolean owner = ownerRole && current.getUserId().equals(order.getOwnerId());
        boolean technician = technicianRole && current.getUserId().equals(order.getTechnicianId());
        if (!owner && !technician) {
            if (technicianRole && !ownerRole) {
                throw BusinessException.forbidden("不能访问未分配给自己的工单");
            }
            throw BusinessException.forbidden("不能访问其他车主的工单");
        }
    }

    private void applyDataScope(QueryWrapper<WorkOrder> wrapper, LoginUser current) {
        if (current.hasAnyRole("ADMIN", "ADVISOR", "INSPECTOR", "CASHIER", "PARTS_MANAGER")) {
            return;
        }
        boolean owner = current.hasRole("OWNER");
        boolean technician = current.hasRole("TECHNICIAN");
        if (owner && technician) {
            wrapper.and(w -> w.eq("owner_id", current.getUserId())
                    .or().eq("technician_id", current.getUserId()));
        } else if (owner) {
            wrapper.eq("owner_id", current.getUserId());
        } else if (technician) {
            wrapper.eq("technician_id", current.getUserId());
        }
    }

    public List<Long> visibleOrderIds(LoginUser current) {
        boolean restricted = !current.hasAnyRole("ADMIN", "ADVISOR", "INSPECTOR", "CASHIER", "PARTS_MANAGER")
                && (current.hasRole("OWNER") || current.hasRole("TECHNICIAN"));
        if (!restricted) {
            return null;
        }
        QueryWrapper<WorkOrder> wrapper = new QueryWrapper<>();
        wrapper.select("id");
        applyDataScope(wrapper, current);
        return workOrderMapper.selectList(wrapper).stream()
                .map(WorkOrder::getId)
                .collect(Collectors.toList());
    }

    public void checkAssignedTechnician(WorkOrder order) {
        if (!SecurityUtils.currentUserId().equals(order.getTechnicianId())) {
            throw BusinessException.forbidden("只能操作分配给自己的维修工单");
        }
    }

    public void transition(WorkOrder order, WorkOrderStatus target, String action, String remark) {
        String from = order.getStatus();
        order.setStatus(target.name());
        if (workOrderMapper.updateById(order) == 0) {
            throw BusinessException.conflict("工单已被其他操作修改，请刷新后重试");
        }
        saveLog(order.getId(), from, target.name(), action, remark);
        dashboardCacheService.evict();
    }

    public void requireStatus(WorkOrder order, WorkOrderStatus expected) {
        if (!expected.name().equals(order.getStatus())) {
            throw BusinessException.conflict("工单当前状态为 " + order.getStatus() + "，不能执行该操作");
        }
    }

    private WorkOrder initializeOrder(Vehicle vehicle, String problemDescription, Long technicianId) {
        WorkOrder order = new WorkOrder();
        order.setOrderNo(BusinessNumbers.next("WO-"));
        order.setOwnerId(vehicle.getOwnerId());
        order.setVehicleId(vehicle.getId());
        order.setAdvisorId(SecurityUtils.currentUserId());
        order.setTechnicianId(technicianId);
        order.setStatus(WorkOrderStatus.PENDING_RECEPTION.name());
        order.setProblemDescription(problemDescription);
        order.setQuoteTotalCents(0L);
        order.setActualTotalCents(0L);
        order.setVersion(0);
        return order;
    }

    private void checkOwner(WorkOrder order) {
        if (!SecurityUtils.currentUserId().equals(order.getOwnerId())) {
            throw BusinessException.forbidden("只能操作自己的报价和工单");
        }
    }

    private void requireTechnician(Long technicianId) {
        User technician = userMapper.selectById(technicianId);
        if (technician == null || !Boolean.TRUE.equals(technician.getEnabled())) {
            throw BusinessException.badRequest("技师不存在或已禁用");
        }
        boolean isTechnician = roleMapper.findByUserId(technicianId).stream()
                .map(Role::getCode).anyMatch("TECHNICIAN"::equals);
        if (!isTechnician) {
            throw BusinessException.badRequest("所选用户不是维修技师");
        }
    }

    private WorkOrderStatus parseStatus(String status) {
        try {
            return WorkOrderStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw BusinessException.badRequest("无效的工单状态");
        }
    }

    private void saveLog(Long orderId, String from, String to, String action, String remark) {
        WorkOrderLog log = new WorkOrderLog();
        log.setOrderId(orderId);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setOperatorId(SecurityUtils.currentUserId());
        log.setAction(action);
        log.setRemark(remark);
        workOrderLogMapper.insert(log);
    }
}
