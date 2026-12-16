package com.autorepair.service;

import com.autorepair.entity.Appointment;
import com.autorepair.entity.InventoryTransaction;
import com.autorepair.entity.MaterialRequisition;
import com.autorepair.entity.MaterialRequisitionItem;
import com.autorepair.entity.Part;
import com.autorepair.entity.QualityInspection;
import com.autorepair.entity.Settlement;
import com.autorepair.entity.User;
import com.autorepair.entity.Vehicle;
import com.autorepair.entity.WorkOrder;
import com.autorepair.entity.WorkOrderAttachment;
import com.autorepair.entity.WorkOrderLog;
import com.autorepair.mapper.PartMapper;
import com.autorepair.mapper.UserMapper;
import com.autorepair.mapper.VehicleMapper;
import com.autorepair.mapper.WorkOrderMapper;
import com.autorepair.vo.AppointmentResponse;
import com.autorepair.vo.AttachmentResponse;
import com.autorepair.vo.InventoryTransactionResponse;
import com.autorepair.vo.QualityInspectionResponse;
import com.autorepair.vo.RequisitionItemResponse;
import com.autorepair.vo.RequisitionResponse;
import com.autorepair.vo.SettlementResponse;
import com.autorepair.vo.VehicleResponse;
import com.autorepair.vo.WorkOrderLogResponse;
import com.autorepair.vo.WorkOrderResponse;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Batch-loads related user, vehicle, work-order, and part metadata to enrich response VOs.
 */
@Service
@RequiredArgsConstructor
public class ReferenceLookupService {
    private final UserMapper userMapper;
    private final VehicleMapper vehicleMapper;
    private final WorkOrderMapper workOrderMapper;
    private final PartMapper partMapper;

    public List<WorkOrderResponse> enrichWorkOrders(List<WorkOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> userIds = orders.stream()
                .flatMap(o -> Stream.of(o.getOwnerId(), o.getAdvisorId(), o.getTechnicianId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> vehicleIds = orders.stream()
                .map(WorkOrder::getVehicleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> users = batchMap(userMapper, userIds, User::getId);
        Map<Long, Vehicle> vehicles = batchMap(vehicleMapper, vehicleIds, Vehicle::getId);
        return orders.stream().map(order -> {
            WorkOrderResponse vo = WorkOrderResponse.from(order);
            vo.setOwnerName(userName(users, order.getOwnerId()));
            vo.setAdvisorName(userName(users, order.getAdvisorId()));
            vo.setTechnicianName(userName(users, order.getTechnicianId()));
            Vehicle vehicle = vehicles.get(order.getVehicleId());
            if (vehicle != null) {
                vo.setPlateNumber(vehicle.getPlateNumber());
                vo.setVehicleModel(vehicleModel(vehicle));
            }
            return vo;
        }).collect(Collectors.toList());
    }

    public WorkOrderResponse enrichWorkOrder(WorkOrder order) {
        return order == null ? null : enrichWorkOrders(List.of(order)).get(0);
    }

    public List<WorkOrderLogResponse> enrichWorkOrderLogs(List<WorkOrderLog> logs) {
        if (logs == null || logs.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> userIds = logs.stream().map(WorkOrderLog::getOperatorId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> users = batchMap(userMapper, userIds, User::getId);
        return logs.stream().map(log -> {
            WorkOrderLogResponse vo = WorkOrderLogResponse.from(log);
            vo.setOperatorName(userName(users, log.getOperatorId()));
            return vo;
        }).collect(Collectors.toList());
    }

    public List<AppointmentResponse> enrichAppointments(List<Appointment> appointments) {
        if (appointments == null || appointments.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> userIds = appointments.stream().map(Appointment::getOwnerId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> vehicleIds = appointments.stream().map(Appointment::getVehicleId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> users = batchMap(userMapper, userIds, User::getId);
        Map<Long, Vehicle> vehicles = batchMap(vehicleMapper, vehicleIds, Vehicle::getId);
        return appointments.stream().map(appt -> {
            AppointmentResponse vo = AppointmentResponse.from(appt);
            vo.setOwnerName(userName(users, appt.getOwnerId()));
            Vehicle vehicle = vehicles.get(appt.getVehicleId());
            if (vehicle != null) {
                vo.setPlateNumber(vehicle.getPlateNumber());
                vo.setVehicleModel(vehicleModel(vehicle));
            }
            return vo;
        }).collect(Collectors.toList());
    }

    public AppointmentResponse enrichAppointment(Appointment appointment) {
        return appointment == null ? null : enrichAppointments(List.of(appointment)).get(0);
    }

    public List<VehicleResponse> enrichVehicles(List<Vehicle> vehicles) {
        if (vehicles == null || vehicles.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> ownerIds = vehicles.stream().map(Vehicle::getOwnerId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> users = batchMap(userMapper, ownerIds, User::getId);
        return vehicles.stream().map(vehicle -> {
            VehicleResponse vo = VehicleResponse.from(vehicle);
            vo.setOwnerName(userName(users, vehicle.getOwnerId()));
            return vo;
        }).collect(Collectors.toList());
    }

    public VehicleResponse enrichVehicle(Vehicle vehicle) {
        return vehicle == null ? null : enrichVehicles(List.of(vehicle)).get(0);
    }

    public List<RequisitionResponse> enrichRequisitions(
            List<MaterialRequisition> requisitions,
            Map<Long, List<MaterialRequisitionItem>> itemsByReqId) {
        if (requisitions == null || requisitions.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> orderIds = requisitions.stream().map(MaterialRequisition::getOrderId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> userIds = requisitions.stream()
                .flatMap(r -> Stream.of(r.getApplicantId(), r.getIssuedBy()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> partIds = itemsByReqId.values().stream()
                .flatMap(Collection::stream)
                .map(MaterialRequisitionItem::getPartId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, WorkOrder> orders = batchMap(workOrderMapper, orderIds, WorkOrder::getId);
        Map<Long, User> users = batchMap(userMapper, userIds, User::getId);
        Map<Long, Part> parts = batchMap(partMapper, partIds, Part::getId);

        return requisitions.stream().map(req -> {
            List<MaterialRequisitionItem> rawItems = itemsByReqId.getOrDefault(req.getId(), Collections.emptyList());
            List<RequisitionItemResponse> itemVos = rawItems.stream().map(item -> {
                RequisitionItemResponse itemVo = RequisitionItemResponse.from(item);
                Part part = parts.get(item.getPartId());
                if (part != null) {
                    itemVo.setPartNo(part.getPartNo());
                    itemVo.setPartName(part.getName());
                    itemVo.setPartUnit(part.getUnit());
                }
                return itemVo;
            }).collect(Collectors.toList());
            RequisitionResponse vo = RequisitionResponse.from(req, itemVos);
            WorkOrder order = orders.get(req.getOrderId());
            vo.setOrderNo(order == null ? null : order.getOrderNo());
            vo.setApplicantName(userName(users, req.getApplicantId()));
            vo.setIssuedByName(userName(users, req.getIssuedBy()));
            return vo;
        }).collect(Collectors.toList());
    }

    public List<QualityInspectionResponse> enrichQualityInspections(List<QualityInspection> inspections) {
        if (inspections == null || inspections.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> orderIds = inspections.stream().map(QualityInspection::getOrderId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> inspectorIds = inspections.stream().map(QualityInspection::getInspectorId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, WorkOrder> orders = batchMap(workOrderMapper, orderIds, WorkOrder::getId);
        Map<Long, User> users = batchMap(userMapper, inspectorIds, User::getId);
        return inspections.stream().map(inspection -> {
            QualityInspectionResponse vo = QualityInspectionResponse.from(inspection);
            WorkOrder order = orders.get(inspection.getOrderId());
            vo.setOrderNo(order == null ? null : order.getOrderNo());
            vo.setInspectorName(userName(users, inspection.getInspectorId()));
            return vo;
        }).collect(Collectors.toList());
    }

    public QualityInspectionResponse enrichQualityInspection(QualityInspection inspection) {
        return inspection == null ? null : enrichQualityInspections(List.of(inspection)).get(0);
    }

    public List<SettlementResponse> enrichSettlements(List<Settlement> settlements) {
        if (settlements == null || settlements.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> orderIds = settlements.stream().map(Settlement::getOrderId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> cashierIds = settlements.stream().map(Settlement::getCashierId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, WorkOrder> orders = batchMap(workOrderMapper, orderIds, WorkOrder::getId);
        Map<Long, User> users = batchMap(userMapper, cashierIds, User::getId);
        return settlements.stream().map(settlement -> {
            SettlementResponse vo = SettlementResponse.from(settlement);
            WorkOrder order = orders.get(settlement.getOrderId());
            vo.setOrderNo(order == null ? null : order.getOrderNo());
            vo.setCashierName(userName(users, settlement.getCashierId()));
            return vo;
        }).collect(Collectors.toList());
    }

    public SettlementResponse enrichSettlement(Settlement settlement) {
        return settlement == null ? null : enrichSettlements(List.of(settlement)).get(0);
    }

    public List<InventoryTransactionResponse> enrichInventoryTransactions(List<InventoryTransaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> partIds = transactions.stream().map(InventoryTransaction::getPartId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> operatorIds = transactions.stream().map(InventoryTransaction::getOperatorId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Part> parts = batchMap(partMapper, partIds, Part::getId);
        Map<Long, User> users = batchMap(userMapper, operatorIds, User::getId);
        return transactions.stream().map(tx -> {
            InventoryTransactionResponse vo = InventoryTransactionResponse.from(tx);
            Part part = parts.get(tx.getPartId());
            if (part != null) {
                vo.setPartNo(part.getPartNo());
                vo.setPartName(part.getName());
            }
            vo.setOperatorName(userName(users, tx.getOperatorId()));
            return vo;
        }).collect(Collectors.toList());
    }

    public List<AttachmentResponse> enrichAttachments(List<WorkOrderAttachment> attachments) {
        if (attachments == null || attachments.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> uploaderIds = attachments.stream().map(WorkOrderAttachment::getUploaderId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> users = batchMap(userMapper, uploaderIds, User::getId);
        return attachments.stream().map(attachment -> {
            AttachmentResponse vo = AttachmentResponse.from(attachment);
            vo.setUploaderName(userName(users, attachment.getUploaderId()));
            return vo;
        }).collect(Collectors.toList());
    }

    public AttachmentResponse enrichAttachment(WorkOrderAttachment attachment) {
        return attachment == null ? null : enrichAttachments(List.of(attachment)).get(0);
    }

    private <T> Map<Long, T> batchMap(BaseMapper<T> mapper, Collection<Long> ids, Function<T, Long> idGetter) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<T> rows = mapper.selectBatchIds(new ArrayList<>(ids));
        return rows.stream().collect(Collectors.toMap(idGetter, Function.identity(), (a, b) -> a));
    }

    private String userName(Map<Long, User> users, Long userId) {
        if (userId == null) {
            return null;
        }
        User user = users.get(userId);
        return user == null ? null : user.getRealName();
    }

    private String vehicleModel(Vehicle vehicle) {
        if (vehicle.getBrand() == null && vehicle.getModel() == null) {
            return null;
        }
        if (vehicle.getBrand() == null) {
            return vehicle.getModel();
        }
        if (vehicle.getModel() == null) {
            return vehicle.getBrand();
        }
        return vehicle.getBrand() + " " + vehicle.getModel();
    }
}
