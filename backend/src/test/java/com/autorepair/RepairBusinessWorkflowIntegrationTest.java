package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RepairBusinessWorkflowIntegrationTest extends AbstractIntegrationTest {

    @Test
    void completeFlowCoversQuoteRejectionReworkNetPartsSettlementPaymentAndDelivery() throws Exception {
        JsonNode created = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", 1, "problemDescription", "完整业务流程", "technicianId", 4), HttpStatus.OK);
        long orderId = created.at("/data/id").asLong();
        api(HttpMethod.POST, "/api/work-orders/" + orderId + "/reception", token("advisor"), null,
                HttpStatus.OK);
        JsonNode firstQuote = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/quote",
                token("advisor"), body("inspectionResult", "首次检测", "items",
                        List.of(repairItem("首次维修报价", 2, 6500))), HttpStatus.OK);
        assertThat(firstQuote.at("/data/quoteTotalCents").asLong()).isEqualTo(13000);

        JsonNode rejected = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/reject-quote",
                token("owner"), body("reason", "报价过高，请重新报价"), HttpStatus.OK);
        assertThat(rejected.at("/data/status").asText()).isEqualTo("INSPECTING");
        JsonNode secondQuote = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/quote",
                token("advisor"), body("inspectionResult", "复检完成", "items",
                        List.of(repairItem("最终维修", 2, 5000))), HttpStatus.OK);
        assertThat(secondQuote.at("/data/quoteTotalCents").asLong()).isEqualTo(10000);
        api(HttpMethod.POST, "/api/work-orders/" + orderId + "/confirm-quote", token("owner"), null,
                HttpStatus.OK);
        JsonNode note = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/repair-notes",
                token("technician"), body("reason", "已更换故障部件"), HttpStatus.OK);
        assertThat(note.at("/data/status").asText()).isEqualTo("REPAIRING");

        JsonNode issued = createIssuedRequisition(orderId, 1, 5);
        long requisitionId = issued.at("/data/id").asLong();
        long itemId = issued.at("/data/items/0/id").asLong();
        assertThat(stock(1)).isEqualTo(45);
        JsonNode returned = api(HttpMethod.POST, "/api/requisitions/" + requisitionId + "/return",
                token("parts"), body("items", List.of(body("requisitionItemId", itemId, "quantity", 2))),
                HttpStatus.OK);
        assertThat(returned.at("/data/items/0/returnedQuantity").asInt()).isEqualTo(2);
        assertThat(stock(1)).isEqualTo(47);
        JsonNode excessiveReturn = api(HttpMethod.POST, "/api/requisitions/" + requisitionId + "/return",
                token("parts"), body("items", List.of(body("requisitionItemId", itemId, "quantity", 4))),
                HttpStatus.CONFLICT);
        assertThat(excessiveReturn.path("message").asText()).isEqualTo("退料数量超过可退数量");
        assertThat(stock(1)).isEqualTo(47);

        api(HttpMethod.POST, "/api/work-orders/" + orderId + "/submit-quality", token("technician"), null,
                HttpStatus.OK);
        JsonNode failed = api(HttpMethod.POST, "/api/quality-inspections", token("inspector"),
                body("orderId", orderId, "result", "FAILED", "remark", "路试异常，返工"), HttpStatus.OK);
        assertThat(failed.at("/data/result").asText()).isEqualTo("FAILED");
        assertThat(orderStatus(orderId)).isEqualTo("REPAIRING");

        JsonNode resubmitted = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/submit-quality",
                token("technician"), null, HttpStatus.OK);
        assertThat(resubmitted.at("/data/status").asText()).isEqualTo("QUALITY_PENDING");
        JsonNode passed = api(HttpMethod.POST, "/api/quality-inspections", token("inspector"),
                body("orderId", orderId, "result", "PASSED", "remark", "返工后复检通过"), HttpStatus.OK);
        assertThat(passed.at("/data/result").asText()).isEqualTo("PASSED");
        assertThat(orderStatus(orderId)).isEqualTo("SETTLEMENT_PENDING");

        JsonNode settlement = api(HttpMethod.POST, "/api/settlements", token("cashier"),
                body("orderId", orderId), HttpStatus.OK);
        long settlementId = settlement.at("/data/id").asLong();
        assertThat(settlement.at("/data/laborAmountCents").asLong()).isEqualTo(10000);
        assertThat(settlement.at("/data/partsAmountCents").asLong()).isEqualTo(20400);
        assertThat(settlement.at("/data/totalAmountCents").asLong()).isEqualTo(30400);
        assertThat(settlement.at("/data/status").asText()).isEqualTo("UNPAID");
        assertThat(jdbcTemplate.queryForObject("SELECT actual_total_cents FROM repair_order WHERE id = ?",
                Long.class, orderId)).isEqualTo(30400);
        JsonNode duplicateSettlement = api(HttpMethod.POST, "/api/settlements", token("cashier"),
                body("orderId", orderId), HttpStatus.CONFLICT);
        assertThat(duplicateSettlement.path("message").asText()).isEqualTo("该工单已生成结算单");

        JsonNode unpaidDelivery = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/deliver",
                token("advisor"), null, HttpStatus.CONFLICT);
        assertThat(unpaidDelivery.path("message").asText()).contains("SETTLEMENT_PENDING");
        assertThat(orderStatus(orderId)).isEqualTo("SETTLEMENT_PENDING");
        assertThat(count("SELECT COUNT(*) FROM work_order_log WHERE order_id = ? AND action = 'DELIVER'",
                orderId)).isZero();

        JsonNode paid = api(HttpMethod.POST, "/api/settlements/" + settlementId + "/pay", token("cashier"),
                body("paymentMethod", "WECHAT"), HttpStatus.OK);
        assertThat(paid.at("/data/status").asText()).isEqualTo("PAID");
        assertThat(paid.at("/data/paymentMethod").asText()).isEqualTo("WECHAT");
        assertThat(paid.at("/data/paidAt").isNull()).isFalse();
        assertThat(orderStatus(orderId)).isEqualTo("PENDING_DELIVERY");
        JsonNode duplicatePayment = api(HttpMethod.POST, "/api/settlements/" + settlementId + "/pay",
                token("cashier"), body("paymentMethod", "CASH"), HttpStatus.CONFLICT);
        assertThat(duplicatePayment.path("message").asText()).isEqualTo("结算单已收款，不能重复支付");

        JsonNode delivered = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/deliver",
                token("advisor"), null, HttpStatus.OK);
        assertThat(delivered.at("/data/status").asText()).isEqualTo("DELIVERED");
        JsonNode logs = api(HttpMethod.GET, "/api/work-orders/" + orderId + "/logs", token("owner"),
                null, HttpStatus.OK);
        assertThat(logs.at("/data").toString()).contains("REJECT_QUOTE", "QUALITY_FAILED",
                "QUALITY_PASSED", "PAY", "DELIVER");

        JsonNode inspections = api(HttpMethod.GET, "/api/quality-inspections?orderId=" + orderId,
                token("technician"), null, HttpStatus.OK);
        assertThat(inspections.at("/data/total").asLong()).isEqualTo(2);
        assertThat(inspections.at("/data/records/0/result").asText()).isEqualTo("PASSED");
        assertThat(inspections.at("/data/records/1/result").asText()).isEqualTo("FAILED");
        JsonNode requisitions = api(HttpMethod.GET,
                "/api/requisitions?orderId=" + orderId + "&status=ISSUED", token("technician"), null,
                HttpStatus.OK);
        assertThat(requisitions.at("/data/total").asLong()).isEqualTo(1);
        assertThat(requisitions.at("/data/records/0/items/0/returnedQuantity").asInt()).isEqualTo(2);
        JsonNode settlements = api(HttpMethod.GET,
                "/api/settlements?orderId=" + orderId + "&status=PAID", token("owner"), null,
                HttpStatus.OK);
        assertThat(settlements.at("/data/total").asLong()).isEqualTo(1);
        assertThat(settlements.at("/data/records/0/totalAmountCents").asLong()).isEqualTo(30400);
        assertThat(count("SELECT COUNT(*) FROM inventory_transaction WHERE requisition_item_id = ? " +
                "AND transaction_type IN ('ISSUE', 'RETURN')", itemId)).isEqualTo(2);
    }

    @Test
    void insufficientStockRollsBackEarlierItemDeductionAndAllIssueArtifacts() throws Exception {
        long orderId = createRepairingOrder();
        JsonNode requisition = api(HttpMethod.POST, "/api/requisitions", token("technician"),
                body("orderId", orderId, "remark", "第二项库存不足", "items", List.of(
                        body("partId", 1, "quantity", 1), body("partId", 2, "quantity", 21))),
                HttpStatus.OK);
        long requisitionId = requisition.at("/data/id").asLong();

        JsonNode failed = api(HttpMethod.POST, "/api/requisitions/" + requisitionId + "/issue",
                token("parts"), null, HttpStatus.CONFLICT);

        assertThat(failed.path("message").asText()).contains("库存不足").contains("发料已回滚");
        assertThat(stock(1)).isEqualTo(50);
        assertThat(stock(2)).isEqualTo(20);
        assertThat(jdbcTemplate.queryForObject("SELECT status FROM material_requisition WHERE id = ?",
                String.class, requisitionId)).isEqualTo("PENDING");
        assertThat(count("SELECT COUNT(*) FROM material_requisition_item WHERE requisition_id = ? " +
                "AND issued_quantity <> 0", requisitionId)).isZero();
        assertThat(count("SELECT COUNT(*) FROM inventory_transaction WHERE transaction_type = 'ISSUE'"))
                .isZero();
        assertThat(count("SELECT COUNT(*) FROM inventory_transaction")).isEqualTo(2);
    }

    @Test
    void repeatedIssueIsRejectedWithoutSecondStockDeductionOrTransaction() throws Exception {
        long orderId = createRepairingOrder();
        LocalDateTime beforeIssue = LocalDateTime.now().minusSeconds(5);
        JsonNode issued = createIssuedRequisition(orderId, 1, 3);
        LocalDateTime issuedAt = LocalDateTime.parse(issued.at("/data/issuedAt").asText().replace(' ', 'T'));
        assertThat(Duration.between(beforeIssue, issuedAt).abs()).isLessThan(Duration.ofMinutes(2));
        long requisitionId = issued.at("/data/id").asLong();
        long itemId = issued.at("/data/items/0/id").asLong();
        assertThat(stock(1)).isEqualTo(47);

        JsonNode repeated = api(HttpMethod.POST, "/api/requisitions/" + requisitionId + "/issue",
                token("parts"), null, HttpStatus.CONFLICT);

        assertThat(repeated.path("message").asText()).contains("ISSUED");
        assertThat(stock(1)).isEqualTo(47);
        assertThat(count("SELECT COUNT(*) FROM inventory_transaction WHERE requisition_item_id = ? " +
                "AND transaction_type = 'ISSUE'", itemId)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT issued_quantity FROM material_requisition_item WHERE id = ?", Integer.class, itemId))
                .isEqualTo(3);
    }

    @Test
    void pendingRequisitionBlocksQualityUntilTechnicianCancelsIt() throws Exception {
        long orderId = createRepairingOrder();
        JsonNode requisition = createRequisition(orderId, 1, 2);
        long requisitionId = requisition.at("/data/id").asLong();

        JsonNode blocked = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/submit-quality",
                token("technician"), null, HttpStatus.CONFLICT);
        assertThat(blocked.path("message").asText()).isEqualTo("仍有待发料领料单，不能提交质检");
        assertThat(orderStatus(orderId)).isEqualTo("REPAIRING");

        JsonNode cancelled = api(HttpMethod.POST, "/api/requisitions/" + requisitionId + "/cancel",
                token("technician"), null, HttpStatus.OK);
        assertThat(cancelled.at("/data/status").asText()).isEqualTo("CANCELLED");
        assertThat(stock(1)).isEqualTo(50);
        JsonNode submitted = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/submit-quality",
                token("technician"), null, HttpStatus.OK);
        assertThat(submitted.at("/data/status").asText()).isEqualTo("QUALITY_PENDING");
        JsonNode repeatedCancel = api(HttpMethod.POST, "/api/requisitions/" + requisitionId + "/cancel",
                token("technician"), null, HttpStatus.CONFLICT);
        assertThat(repeatedCancel.path("message").asText()).contains("CANCELLED");
    }

    @Test
    void returnItemMustBelongToRequisitionAndFailedReturnDoesNotChangeStock() throws Exception {
        long orderId = createRepairingOrder();
        JsonNode first = createIssuedRequisition(orderId, 1, 2);
        JsonNode second = createIssuedRequisition(orderId, 2, 2);
        long firstRequisitionId = first.at("/data/id").asLong();
        long otherItemId = second.at("/data/items/0/id").asLong();
        int firstStock = stock(1);
        int secondStock = stock(2);

        JsonNode mismatch = api(HttpMethod.POST, "/api/requisitions/" + firstRequisitionId + "/return",
                token("parts"), body("items", List.of(body("requisitionItemId", otherItemId, "quantity", 1))),
                HttpStatus.BAD_REQUEST);

        assertThat(mismatch.path("message").asText()).isEqualTo("退料明细与领料单不匹配");
        assertThat(stock(1)).isEqualTo(firstStock);
        assertThat(stock(2)).isEqualTo(secondStock);
        assertThat(count("SELECT COUNT(*) FROM inventory_transaction WHERE transaction_type = 'RETURN'"))
                .isZero();
    }
}
