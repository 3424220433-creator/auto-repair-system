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
import com.autorepair.entity.WorkOrderLog;
import com.autorepair.mapper.PartMapper;
import com.autorepair.mapper.UserMapper;
import com.autorepair.mapper.VehicleMapper;
import com.autorepair.mapper.WorkOrderMapper;
import com.autorepair.vo.AppointmentResponse;
import com.autorepair.vo.InventoryTransactionResponse;
import com.autorepair.vo.QualityInspectionResponse;
import com.autorepair.vo.RequisitionResponse;
import com.autorepair.vo.SettlementResponse;
import com.autorepair.vo.VehicleResponse;
import com.autorepair.vo.WorkOrderLogResponse;
import com.autorepair.vo.WorkOrderResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReferenceLookupServiceTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private VehicleMapper vehicleMapper;
    @Mock
    private WorkOrderMapper workOrderMapper;
    @Mock
    private PartMapper partMapper;

    @InjectMocks
    private ReferenceLookupService service;

    @Test
    void returnsEmptyOrNullForEmptyInputsWithoutHittingMappers() {
        assertThat(service.enrichWorkOrders(Collections.emptyList())).isEmpty();
        assertThat(service.enrichWorkOrder(null)).isNull();
        assertThat(service.enrichWorkOrderLogs(null)).isEmpty();
        assertThat(service.enrichAppointments(Collections.emptyList())).isEmpty();
        assertThat(service.enrichAppointment(null)).isNull();
        assertThat(service.enrichVehicles(null)).isEmpty();
        assertThat(service.enrichVehicle(null)).isNull();
        assertThat(service.enrichRequisitions(Collections.emptyList(), Map.of())).isEmpty();
        assertThat(service.enrichQualityInspections(null)).isEmpty();
        assertThat(service.enrichQualityInspection(null)).isNull();
        assertThat(service.enrichSettlements(Collections.emptyList())).isEmpty();
        assertThat(service.enrichSettlement(null)).isNull();
        assertThat(service.enrichInventoryTransactions(Collections.emptyList())).isEmpty();

        verifyNoInteractions(userMapper, vehicleMapper, workOrderMapper, partMapper);
    }

    @Test
    void enrichWorkOrdersAppointmentsVehiclesAndLogsPopulateReadableMetadata() {
        User owner = user(2L, "张三");
        User advisor = user(3L, "李顾问");
        User tech = user(4L, "王技师");
        Vehicle fullVehicle = vehicle(10L, 2L, "京A88888", "比亚迪", "汉EV");
        Vehicle brandOnlyVehicle = vehicle(11L, 999L, "沪B12345", "特斯拉", null);

        when(userMapper.selectBatchIds(anyCollection())).thenAnswer(inv -> {
            Collection<?> ids = inv.getArgument(0);
            return List.of(owner, advisor, tech).stream()
                    .filter(u -> ids.contains(u.getId()))
                    .toList();
        });
        when(vehicleMapper.selectBatchIds(anyCollection())).thenReturn(List.of(fullVehicle, brandOnlyVehicle));

        WorkOrder order = new WorkOrder();
        order.setId(100L);
        order.setOrderNo("WO-2026-001");
        order.setOwnerId(2L);
        order.setAdvisorId(3L);
        order.setTechnicianId(4L);
        order.setVehicleId(10L);
        order.setStatus("REPAIRING");

        WorkOrderResponse orderVo = service.enrichWorkOrder(order);
        assertThat(orderVo.getOwnerName()).isEqualTo("张三");
        assertThat(orderVo.getAdvisorName()).isEqualTo("李顾问");
        assertThat(orderVo.getTechnicianName()).isEqualTo("王技师");
        assertThat(orderVo.getPlateNumber()).isEqualTo("京A88888");
        assertThat(orderVo.getVehicleModel()).isEqualTo("比亚迪 汉EV");

        Appointment appt = new Appointment();
        appt.setId(20L);
        appt.setOwnerId(2L);
        appt.setVehicleId(11L);
        AppointmentResponse apptVo = service.enrichAppointment(appt);
        assertThat(apptVo.getOwnerName()).isEqualTo("张三");
        assertThat(apptVo.getPlateNumber()).isEqualTo("沪B12345");
        assertThat(apptVo.getVehicleModel()).isEqualTo("特斯拉");

        VehicleResponse missingOwnerVehicle = service.enrichVehicle(brandOnlyVehicle);
        assertThat(missingOwnerVehicle.getOwnerName()).isNull();

        WorkOrderLog log = new WorkOrderLog();
        log.setId(1L);
        log.setOperatorId(3L);
        log.setCreatedAt(LocalDateTime.now());
        List<WorkOrderLogResponse> logVos = service.enrichWorkOrderLogs(List.of(log));
        assertThat(logVos.get(0).getOperatorName()).isEqualTo("李顾问");
    }

    @Test
    void enrichRequisitionsQualitySettlementsAndInventoryTransactionsPopulateReferences() {
        User tech = user(4L, "王技师");
        User partsUser = user(5L, "赵库管");
        User inspector = user(6L, "钱质检");
        User cashier = user(7L, "孙结算");

        WorkOrder order = new WorkOrder();
        order.setId(100L);
        order.setOrderNo("WO-2026-009");

        Part part = new Part();
        part.setId(30L);
        part.setPartNo("P-030");
        part.setName("火花塞");
        part.setUnit("支");

        when(userMapper.selectBatchIds(anyCollection())).thenReturn(List.of(tech, partsUser, inspector, cashier));
        when(workOrderMapper.selectBatchIds(anyCollection())).thenReturn(List.of(order));
        when(partMapper.selectBatchIds(anyCollection())).thenReturn(List.of(part));

        MaterialRequisition req = new MaterialRequisition();
        req.setId(50L);
        req.setRequisitionNo("REQ-050");
        req.setOrderId(100L);
        req.setApplicantId(4L);
        req.setIssuedBy(5L);
        MaterialRequisitionItem item = new MaterialRequisitionItem();
        item.setId(501L);
        item.setRequisitionId(50L);
        item.setPartId(30L);
        item.setRequestedQuantity(4);

        List<RequisitionResponse> reqVos = service.enrichRequisitions(List.of(req), Map.of(50L, List.of(item)));
        assertThat(reqVos).hasSize(1);
        assertThat(reqVos.get(0).getOrderNo()).isEqualTo("WO-2026-009");
        assertThat(reqVos.get(0).getApplicantName()).isEqualTo("王技师");
        assertThat(reqVos.get(0).getIssuedByName()).isEqualTo("赵库管");
        assertThat(reqVos.get(0).getItems().get(0).getPartNo()).isEqualTo("P-030");
        assertThat(reqVos.get(0).getItems().get(0).getPartName()).isEqualTo("火花塞");
        assertThat(reqVos.get(0).getItems().get(0).getPartUnit()).isEqualTo("支");

        QualityInspection inspection = new QualityInspection();
        inspection.setId(60L);
        inspection.setOrderId(100L);
        inspection.setInspectorId(6L);
        QualityInspectionResponse inspectionVo = service.enrichQualityInspection(inspection);
        assertThat(inspectionVo.getOrderNo()).isEqualTo("WO-2026-009");
        assertThat(inspectionVo.getInspectorName()).isEqualTo("钱质检");

        Settlement settlement = new Settlement();
        settlement.setId(70L);
        settlement.setOrderId(100L);
        settlement.setCashierId(7L);
        SettlementResponse settlementVo = service.enrichSettlement(settlement);
        assertThat(settlementVo.getOrderNo()).isEqualTo("WO-2026-009");
        assertThat(settlementVo.getCashierName()).isEqualTo("孙结算");

        InventoryTransaction tx = new InventoryTransaction();
        tx.setId(80L);
        tx.setPartId(30L);
        tx.setOperatorId(5L);
        List<InventoryTransactionResponse> txVos = service.enrichInventoryTransactions(List.of(tx));
        assertThat(txVos.get(0).getPartNo()).isEqualTo("P-030");
        assertThat(txVos.get(0).getPartName()).isEqualTo("火花塞");
        assertThat(txVos.get(0).getOperatorName()).isEqualTo("赵库管");
    }

    private User user(Long id, String realName) {
        User user = new User();
        user.setId(id);
        user.setRealName(realName);
        return user;
    }

    private Vehicle vehicle(Long id, Long ownerId, String plate, String brand, String model) {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(id);
        vehicle.setOwnerId(ownerId);
        vehicle.setPlateNumber(plate);
        vehicle.setBrand(brand);
        vehicle.setModel(model);
        return vehicle;
    }
}
