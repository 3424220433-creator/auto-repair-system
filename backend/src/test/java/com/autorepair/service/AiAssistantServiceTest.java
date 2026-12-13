package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.dto.AiPrecheckRequest;
import com.autorepair.entity.Part;
import com.autorepair.entity.QualityInspection;
import com.autorepair.entity.RepairItem;
import com.autorepair.entity.Settlement;
import com.autorepair.entity.Vehicle;
import com.autorepair.entity.WorkOrder;
import com.autorepair.mapper.PartMapper;
import com.autorepair.mapper.QualityInspectionMapper;
import com.autorepair.mapper.RepairItemMapper;
import com.autorepair.mapper.SettlementMapper;
import com.autorepair.vo.AiOrderSummaryResponse;
import com.autorepair.vo.AiPrecheckResponse;
import com.autorepair.vo.WorkOrderResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiAssistantServiceTest {

    @Mock private AiGatewayClient aiGatewayClient;
    @Mock private VehicleService vehicleService;
    @Mock private WorkOrderService workOrderService;
    @Mock private ReferenceLookupService referenceLookupService;
    @Mock private PartMapper partMapper;
    @Mock private RepairItemMapper repairItemMapper;
    @Mock private QualityInspectionMapper qualityMapper;
    @Mock private SettlementMapper settlementMapper;

    private AiAssistantService service;

    @BeforeEach
    void setUp() {
        service = new AiAssistantService(
                aiGatewayClient, vehicleService, workOrderService, referenceLookupService,
                partMapper, repairItemMapper, qualityMapper, settlementMapper, new ObjectMapper()
        );
    }

    @Test
    void precheckUsesLlmWhenConfiguredAndEnforcesVehicleOwnership() {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(1L);
        vehicle.setBrand("比亚迪");
        vehicle.setModel("宋");
        vehicle.setPlateNumber("沪DEMO01");
        vehicle.setMileage(28000);
        when(vehicleService.requireVehicle(1L)).thenReturn(vehicle);

        Part brakePart = new Part();
        brakePart.setName("演示制动片");
        brakePart.setPartNo("PART-DEMO-002");
        brakePart.setStockQuantity(20);
        brakePart.setUnit("套");
        when(partMapper.selectList(any())).thenReturn(List.of(brakePart));
        when(aiGatewayClient.isConfigured()).thenReturn(true);
        when(aiGatewayClient.chat(anyString(), anyString())).thenReturn(
                "```json\n{\"category\":\"制动系统\",\"severity\":\"高\",\"suggestedChecks\":[\"检查前刹车片厚度\"],\"recommendedParts\":[],\"estimatedNote\":\"建议尽快检测\"}\n```"
        );

        AiPrecheckRequest request = new AiPrecheckRequest();
        request.setVehicleId(1L);
        request.setProblemDescription("踩刹车时异响");
        AiPrecheckResponse result = service.precheck(request);

        verify(vehicleService).checkOwnership(vehicle);
        assertThat(result.getProvider()).isEqualTo("LLM_API");
        assertThat(result.getCategory()).isEqualTo("制动系统");
        assertThat(result.getRecommendedParts()).isNotEmpty();
    }

    @Test
    void precheckRejectsUnauthorizedVehicleAndFallsBackWhenLlmFails() {
        Vehicle foreignVehicle = new Vehicle();
        foreignVehicle.setId(2L);
        when(vehicleService.requireVehicle(2L)).thenReturn(foreignVehicle);
        doThrow(BusinessException.forbidden("不能访问其他车主的车辆")).when(vehicleService).checkOwnership(foreignVehicle);

        AiPrecheckRequest forbiddenReq = new AiPrecheckRequest();
        forbiddenReq.setVehicleId(2L);
        forbiddenReq.setProblemDescription("异响");
        assertThatThrownBy(() -> service.precheck(forbiddenReq)).isInstanceOf(BusinessException.class);

        when(partMapper.selectList(any())).thenReturn(List.of());
        when(aiGatewayClient.isConfigured()).thenReturn(true);
        when(aiGatewayClient.chat(anyString(), anyString()))
                .thenThrow(new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "timeout"));

        AiPrecheckRequest fallbackReq = new AiPrecheckRequest();
        fallbackReq.setProblemDescription("发动机机油渗漏需要保养");
        AiPrecheckResponse fallback = service.precheck(fallbackReq);
        assertThat(fallback.getProvider()).isEqualTo("RULE_FALLBACK");
        assertThat(fallback.getCategory()).isEqualTo("动力总成与常规保养");
    }

    @Test
    void summarizeWorkOrderChecksAccessAndAggregatesCostAndInspection() {
        WorkOrder order = new WorkOrder();
        order.setId(5L);
        order.setOrderNo("WO-005");
        order.setVehicleId(1L);
        order.setStatus("SETTLEMENT_PENDING");
        order.setProblemDescription("刹车异响");
        order.setInspectionResult("前轮刹车片磨损");
        order.setQuoteTotalCents(32800L);
        when(workOrderService.requireOrder(5L)).thenReturn(order);

        WorkOrderResponse vo = WorkOrderResponse.from(order);
        vo.setPlateNumber("沪DEMO01");
        when(referenceLookupService.enrichWorkOrder(order)).thenReturn(vo);

        RepairItem item = new RepairItem();
        item.setItemName("更换前刹车片");
        when(repairItemMapper.selectList(any())).thenReturn(List.of(item));

        QualityInspection qi = new QualityInspection();
        qi.setResult("PASSED");
        qi.setRemark("路试正常");
        when(qualityMapper.selectOne(any())).thenReturn(qi);

        Settlement settlement = new Settlement();
        settlement.setSettlementNo("SET-005");
        settlement.setLaborAmountCents(10000L);
        settlement.setPartsAmountCents(22800L);
        settlement.setTotalAmountCents(32800L);
        settlement.setStatus("UNPAID");
        when(settlementMapper.selectOne(any())).thenReturn(settlement);
        when(aiGatewayClient.isConfigured()).thenReturn(false);

        AiOrderSummaryResponse summary = service.summarizeWorkOrder(5L);

        verify(workOrderService).checkReadAccess(order);
        assertThat(summary.getProvider()).isEqualTo("RULE_FALLBACK");
        assertThat(summary.getSummary()).contains("WO-005", "更换前刹车片", "PASSED");
        assertThat(summary.getCostBreakdown()).contains("328.00");
        assertThat(summary.getNextStepAdvice()).contains("结算");
    }
}
