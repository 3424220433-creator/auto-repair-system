package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class VehicleHistoryAndEnrichmentIntegrationTest extends AbstractIntegrationTest {

    @Test
    void endpointsExposeEnrichedAssociationFieldsAndVehicleHistoryRespectsScope() throws Exception {
        // 1. Seeded vehicle & appointment expose owner name and vehicle plate/model
        JsonNode vehicles = api(HttpMethod.GET, "/api/vehicles", token("owner"), null, HttpStatus.OK);
        assertThat(vehicles.at("/data/records/0/ownerName").asText()).isEqualTo("演示车主");

        JsonNode appointments = api(HttpMethod.GET, "/api/appointments", token("owner"), null, HttpStatus.OK);
        assertThat(appointments.at("/data/records/0/ownerName").asText()).isEqualTo("演示车主");
        assertThat(appointments.at("/data/records/0/plateNumber").asText()).isEqualTo("沪DEMO01");
        assertThat(appointments.at("/data/records/0/vehicleModel").asText()).isEqualTo("演示品牌 演示车型");

        // 2. Complete one full order on vehicle 1 (assigned to technician #4)
        long completedOrderId = createRepairingOrder();
        createIssuedRequisition(completedOrderId, 1, 2);
        api(HttpMethod.POST, "/api/work-orders/" + completedOrderId + "/submit-quality", token("technician"), null,
                HttpStatus.OK);
        api(HttpMethod.POST, "/api/quality-inspections", token("inspector"),
                body("orderId", completedOrderId, "result", "PASSED", "remark", "检验合格"), HttpStatus.OK);
        JsonNode settlement = api(HttpMethod.POST, "/api/settlements", token("cashier"),
                body("orderId", completedOrderId), HttpStatus.OK);
        long settlementId = settlement.at("/data/id").asLong();
        api(HttpMethod.POST, "/api/settlements/" + settlementId + "/pay", token("cashier"),
                body("paymentMethod", "ALIPAY"), HttpStatus.OK);
        api(HttpMethod.POST, "/api/work-orders/" + completedOrderId + "/deliver", token("advisor"), null,
                HttpStatus.OK);

        // 3. Create a second unassigned order on vehicle 1 (technicianId omitted)
        JsonNode secondOrder = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", 1, "problemDescription", "第二次保养检查"), HttpStatus.OK);
        long secondOrderId = secondOrder.at("/data/id").asLong();
        String completedOrderNo = api(HttpMethod.GET, "/api/work-orders/" + completedOrderId, token("owner"), null,
                HttpStatus.OK).at("/data/orderNo").asText();

        // 4. Verify enriched fields across list/detail endpoints
        JsonNode orderDetail = api(HttpMethod.GET, "/api/work-orders/" + completedOrderId, token("owner"), null,
                HttpStatus.OK);
        assertThat(orderDetail.at("/data/ownerName").asText()).isEqualTo("演示车主");
        assertThat(orderDetail.at("/data/advisorName").asText()).isEqualTo("演示服务顾问");
        assertThat(orderDetail.at("/data/technicianName").asText()).isEqualTo("演示维修技师");
        assertThat(orderDetail.at("/data/plateNumber").asText()).isEqualTo("沪DEMO01");

        JsonNode logs = api(HttpMethod.GET, "/api/work-orders/" + completedOrderId + "/logs", token("owner"), null,
                HttpStatus.OK);
        assertThat(logs.at("/data/0/operatorName").asText()).isNotBlank();

        JsonNode requisitions = api(HttpMethod.GET, "/api/requisitions?orderId=" + completedOrderId, token("parts"),
                null, HttpStatus.OK);
        assertThat(requisitions.at("/data/records/0/orderNo").asText()).isEqualTo(completedOrderNo);
        assertThat(requisitions.at("/data/records/0/applicantName").asText()).isEqualTo("演示维修技师");
        assertThat(requisitions.at("/data/records/0/issuedByName").asText()).isEqualTo("演示配件管理员");
        assertThat(requisitions.at("/data/records/0/items/0/partName").asText()).isEqualTo("演示机油滤清器");
        assertThat(requisitions.at("/data/records/0/items/0/partNo").asText()).isEqualTo("PART-DEMO-001");
        assertThat(requisitions.at("/data/records/0/items/0/partUnit").asText()).isEqualTo("个");

        JsonNode inspections = api(HttpMethod.GET, "/api/quality-inspections?orderId=" + completedOrderId,
                token("inspector"), null, HttpStatus.OK);
        assertThat(inspections.at("/data/records/0/orderNo").asText()).isEqualTo(completedOrderNo);
        assertThat(inspections.at("/data/records/0/inspectorName").asText()).isEqualTo("演示质检员");

        JsonNode settlements = api(HttpMethod.GET, "/api/settlements?orderId=" + completedOrderId, token("cashier"),
                null, HttpStatus.OK);
        assertThat(settlements.at("/data/records/0/orderNo").asText()).isEqualTo(completedOrderNo);
        assertThat(settlements.at("/data/records/0/cashierName").asText()).isEqualTo("演示结算员");

        JsonNode inventory = api(HttpMethod.GET, "/api/inventory-transactions", token("parts"), null, HttpStatus.OK);
        assertThat(inventory.at("/data/records/0/partName").asText()).isEqualTo("演示机油滤清器");
        assertThat(inventory.at("/data/records/0/operatorName").asText()).isEqualTo("演示配件管理员");

        // 5. Verify vehicle history aggregation & access control
        JsonNode ownerHistory = api(HttpMethod.GET, "/api/vehicles/1/history", token("owner"), null, HttpStatus.OK);
        assertThat(ownerHistory.at("/data/vehicle/ownerName").asText()).isEqualTo("演示车主");
        assertThat(ownerHistory.at("/data/totalOrders").asInt()).isEqualTo(2);
        assertThat(ownerHistory.at("/data/completedOrders").asLong()).isEqualTo(1);
        assertThat(ownerHistory.at("/data/totalSpentCents").asLong()).isEqualTo(23600);
        assertThat(ownerHistory.at("/data/orders").size()).isEqualTo(2);
        assertThat(ownerHistory.at("/data/orders/0/id").asLong()).isEqualTo(secondOrderId);

        JsonNode techHistory = api(HttpMethod.GET, "/api/vehicles/1/history", token("technician"), null, HttpStatus.OK);
        assertThat(techHistory.at("/data/totalOrders").asInt()).isEqualTo(1);
        assertThat(techHistory.at("/data/orders/0/id").asLong()).isEqualTo(completedOrderId);

        String otherOwnerToken = registerAndLogin("other_hist_owner", "OwnerPass123!");
        api(HttpMethod.GET, "/api/vehicles/1/history", otherOwnerToken, null, HttpStatus.FORBIDDEN);
        api(HttpMethod.GET, "/api/vehicles/999/history", token("admin"), null, HttpStatus.NOT_FOUND);
    }
}
