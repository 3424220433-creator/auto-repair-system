package com.autorepair.service;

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
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Provides RBAC-scoped AI fault pre-checking and work-order summarization with deterministic offline fallback.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAssistantService {
    private static final String PROVIDER_LLM = "LLM_API";
    private static final String PROVIDER_FALLBACK = "RULE_FALLBACK";

    private final AiGatewayClient aiGatewayClient;
    private final VehicleService vehicleService;
    private final WorkOrderService workOrderService;
    private final ReferenceLookupService referenceLookupService;
    private final PartMapper partMapper;
    private final RepairItemMapper repairItemMapper;
    private final QualityInspectionMapper qualityMapper;
    private final SettlementMapper settlementMapper;
    private final ObjectMapper objectMapper;

    public AiPrecheckResponse precheck(AiPrecheckRequest request) {
        String vehicleContext = "未指定具体车辆";
        if (request.getVehicleId() != null) {
            Vehicle vehicle = vehicleService.requireVehicle(request.getVehicleId());
            vehicleService.checkOwnership(vehicle);
            vehicleContext = String.format("%s %s（%s，里程 %d km）",
                    nullToEmpty(vehicle.getBrand()),
                    nullToEmpty(vehicle.getModel()),
                    vehicle.getPlateNumber(),
                    vehicle.getMileage() == null ? 0 : vehicle.getMileage());
        }

        List<Part> enabledParts = partMapper.selectList(
                new QueryWrapper<Part>().eq("enabled", 1).orderByAsc("id"));
        List<String> matchedParts = matchParts(request.getProblemDescription(), enabledParts);

        if (aiGatewayClient.isConfigured()) {
            try {
                String systemPrompt = "你是汽车维修门店智能顾问，请仅返回紧凑 JSON，包含字段："
                        + "category(string), severity(string: 低/中/高), suggestedChecks(string数组), "
                        + "recommendedParts(string数组), estimatedNote(string)。不要输出额外解释。";
                String partCatalog = enabledParts.stream()
                        .limit(20)
                        .map(p -> p.getName() + "(" + p.getPartNo() + ")")
                        .reduce((a, b) -> a + "、" + b)
                        .orElse("暂无配件");
                String userPrompt = String.format("车辆信息：%s\n故障描述：%s\n本店可选配件：%s",
                        vehicleContext, request.getProblemDescription(), partCatalog);
                JsonNode json = parseJsonPayload(aiGatewayClient.chat(systemPrompt, userPrompt));
                List<String> checks = readStringList(json.get("suggestedChecks"));
                List<String> parts = readStringList(json.get("recommendedParts"));
                if (parts.isEmpty()) {
                    parts = matchedParts;
                }
                return new AiPrecheckResponse(
                        textOrDefault(json, "category", "综合检查"),
                        textOrDefault(json, "severity", "中"),
                        checks.isEmpty() ? List.of("门店技师实车检测故障码与对应总成") : checks,
                        parts,
                        textOrDefault(json, "estimatedNote", "具体工时及配件费用以服务顾问实车检测报价为准"),
                        PROVIDER_LLM
                );
            } catch (Exception ex) {
                log.warn("AI precheck LLM call failed, falling back to local rules: {}", ex.getMessage());
            }
        }

        return buildFallbackPrecheck(request.getProblemDescription(), vehicleContext, matchedParts);
    }

    public AiOrderSummaryResponse summarizeWorkOrder(Long orderId) {
        WorkOrder order = workOrderService.requireOrder(orderId);
        workOrderService.checkReadAccess(order);
        WorkOrderResponse enriched = referenceLookupService.enrichWorkOrder(order);

        List<RepairItem> repairItems = repairItemMapper.selectList(
                new QueryWrapper<RepairItem>().eq("order_id", orderId).orderByAsc("id"));
        QualityInspection latestInspection = qualityMapper.selectOne(
                new QueryWrapper<QualityInspection>().eq("order_id", orderId).orderByDesc("id").last("LIMIT 1"));
        Settlement settlement = settlementMapper.selectOne(
                new QueryWrapper<Settlement>().eq("order_id", orderId));

        String costBreakdown = buildCostBreakdown(order, repairItems, settlement);
        String nextAdvice = nextStepAdvice(order.getStatus());

        if (aiGatewayClient.isConfigured()) {
            try {
                String systemPrompt = "你是汽车维修客服助理，请基于给定真实工单数据生成简明中文总结，"
                        + "仅返回 JSON，包含 summary(string)、costBreakdown(string)、nextStepAdvice(string)。";
                String userPrompt = String.format(
                        "工单号：%s\n状态：%s\n车辆：%s %s\n故障描述：%s\n检测结果：%s\n维修项目数：%d\n费用明细：%s\n最新质检：%s",
                        enriched.getOrderNo(),
                        enriched.getStatus(),
                        nullToEmpty(enriched.getPlateNumber()),
                        nullToEmpty(enriched.getVehicleModel()),
                        enriched.getProblemDescription(),
                        nullToEmpty(enriched.getInspectionResult()),
                        repairItems.size(),
                        costBreakdown,
                        latestInspection == null ? "尚无质检记录" : latestInspection.getResult() + "（" + latestInspection.getRemark() + "）"
                );
                JsonNode json = parseJsonPayload(aiGatewayClient.chat(systemPrompt, userPrompt));
                return new AiOrderSummaryResponse(
                        order.getId(),
                        order.getOrderNo(),
                        order.getStatus(),
                        textOrDefault(json, "summary", buildFallbackSummary(enriched, repairItems, latestInspection)),
                        textOrDefault(json, "costBreakdown", costBreakdown),
                        textOrDefault(json, "nextStepAdvice", nextAdvice),
                        PROVIDER_LLM
                );
            } catch (Exception ex) {
                log.warn("AI order summary LLM call failed, falling back to local template: {}", ex.getMessage());
            }
        }

        return new AiOrderSummaryResponse(
                order.getId(),
                order.getOrderNo(),
                order.getStatus(),
                buildFallbackSummary(enriched, repairItems, latestInspection),
                costBreakdown,
                nextAdvice,
                PROVIDER_FALLBACK
        );
    }

    private AiPrecheckResponse buildFallbackPrecheck(String description, String vehicleContext, List<String> matchedParts) {
        String text = description == null ? "" : description.toLowerCase(Locale.ROOT);
        if (containsAny(text, "刹", "制动", "跑偏", "刹车")) {
            return new AiPrecheckResponse(
                    "制动与安全系统",
                    "高",
                    List.of("检查前后刹车片厚度及磨损均匀度", "检查刹车盘划痕、跳动量及制动液液位"),
                    matchedParts.isEmpty() ? List.of("制动片组件（建议到店核对规格）") : matchedParts,
                    "涉及行车制动安全，建议减少高速行驶并尽快安排接车检测（" + vehicleContext + "）。",
                    PROVIDER_FALLBACK
            );
        }
        if (containsAny(text, "机油", "保养", "滤", "异响", "抖动", "发动机")) {
            return new AiPrecheckResponse(
                    "动力总成与常规保养",
                    "中",
                    List.of("读取发动机 ECU 故障码并排查怠速工况", "检查机油液位油质、滤清器及皮带张紧度"),
                    matchedParts.isEmpty() ? List.of("机油滤清器/保养耗材") : matchedParts,
                    "建议结合上次保养里程安排检测与报价（" + vehicleContext + "）。",
                    PROVIDER_FALLBACK
            );
        }
        if (containsAny(text, "电瓶", "灯", "空调", "制冷", "启动")) {
            return new AiPrecheckResponse(
                    "电气与空调系统",
                    "中",
                    List.of("检测蓄电池健康度与发电机输出电压", "检查空调冷媒压力或相关保险丝回路"),
                    matchedParts,
                    "具体以门店诊断仪读数与服务顾问报价为准（" + vehicleContext + "）。",
                    PROVIDER_FALLBACK
            );
        }
        return new AiPrecheckResponse(
                "综合故障排查",
                "中",
                List.of("读取全车电控系统故障码", "由服务顾问与维修技师共同路试及举升检查"),
                matchedParts,
                "待接车检测后由服务顾问出具正式维修项目与报价单（" + vehicleContext + "）。",
                PROVIDER_FALLBACK
        );
    }

    private List<String> matchParts(String description, List<Part> enabledParts) {
        String normalized = description == null ? "" : description.toLowerCase(Locale.ROOT);
        List<String> matched = new ArrayList<>();
        for (Part part : enabledParts) {
            String name = part.getName() == null ? "" : part.getName().toLowerCase(Locale.ROOT);
            if ((containsAny(normalized, "制动", "刹") && name.contains("制动"))
                    || (containsAny(normalized, "滤", "机油", "保养") && name.contains("滤"))
                    || (!name.isBlank() && normalized.contains(name))) {
                matched.add(part.getName() + "（" + part.getPartNo() + "，现存 " + part.getStockQuantity() + part.getUnit() + "）");
            }
        }
        return matched;
    }

    private String buildCostBreakdown(WorkOrder order, List<RepairItem> items, Settlement settlement) {
        String quoteText = "报价合计 " + formatYuan(order.getQuoteTotalCents()) + " 元（" + items.size() + " 项维修项目）";
        if (settlement == null) {
            return quoteText + "；暂未生成正式结算单。";
        }
        return quoteText + String.format("；结算单 %s：工时项目 %s 元 + 净配件 %s 元 = 实收合计 %s 元（%s）。",
                settlement.getSettlementNo(),
                formatYuan(settlement.getLaborAmountCents()),
                formatYuan(settlement.getPartsAmountCents()),
                formatYuan(settlement.getTotalAmountCents()),
                settlement.getStatus());
    }

    private String buildFallbackSummary(WorkOrderResponse order, List<RepairItem> items, QualityInspection inspection) {
        StringBuilder sb = new StringBuilder();
        sb.append("工单 ").append(order.getOrderNo())
                .append("（车辆 ").append(StringUtils.hasText(order.getPlateNumber()) ? order.getPlateNumber() : "#" + order.getVehicleId())
                .append("）当前处于 ").append(order.getStatus()).append(" 状态。");
        sb.append("主诉故障：").append(order.getProblemDescription()).append("。");
        if (StringUtils.hasText(order.getInspectionResult())) {
            sb.append("检测结论：").append(order.getInspectionResult()).append("。");
        }
        if (!items.isEmpty()) {
            String itemNames = items.stream().map(RepairItem::getItemName).reduce((a, b) -> a + "、").orElse("");
            sb.append("拟定/执行维修项目：").append(itemNames).append("。");
        }
        if (inspection != null) {
            sb.append("最近质检结果：").append(inspection.getResult()).append("（").append(inspection.getRemark()).append("）。");
        }
        return sb.toString();
    }

    private String nextStepAdvice(String status) {
        if (status == null) {
            return "请查看工单最新状态";
        }
        return switch (status) {
            case "PENDING_RECEPTION" -> "等待服务顾问确认接车";
            case "INSPECTING" -> "建议服务顾问尽快指派技师并提交检测报价";
            case "QUOTE_PENDING" -> "等待车主查看并确认或驳回维修报价";
            case "REPAIRING" -> "技师维修中，完成后提交质检（如有待发料领料单需先处理）";
            case "QUALITY_PENDING" -> "等待质检员检验维修质量";
            case "SETTLEMENT_PENDING" -> "质检已通过，可由结算员生成结算单并确认收款";
            case "PENDING_DELIVERY" -> "款项已结清，等待服务顾问办理交车";
            case "DELIVERED" -> "工单已闭环交车，可归档留存";
            default -> "请关注工单后续流转";
        };
    }

    private JsonNode parseJsonPayload(String raw) throws Exception {
        String cleaned = raw == null ? "" : raw.trim();
        if (cleaned.startsWith("```")) {
            int firstNewline = cleaned.indexOf('\n');
            int lastFence = cleaned.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                cleaned = cleaned.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return objectMapper.readTree(cleaned);
    }

    private List<String> readStringList(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node != null && node.isArray()) {
            node.forEach(item -> {
                String value = item.asText();
                if (StringUtils.hasText(value)) {
                    list.add(value.trim());
                }
            });
        }
        return list;
    }

    private String textOrDefault(JsonNode json, String field, String fallback) {
        JsonNode node = json == null ? null : json.get(field);
        if (node == null || node.isNull() || !StringUtils.hasText(node.asText())) {
            return fallback;
        }
        return node.asText().trim();
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private String formatYuan(Long cents) {
        long value = cents == null ? 0L : cents;
        return BigDecimal.valueOf(value).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP).toPlainString();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
