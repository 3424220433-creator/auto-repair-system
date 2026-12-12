package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class DashboardIntegrationTest extends AbstractIntegrationTest {

    @Test
    void summaryIsAvailableToOperationalRolesOnly() throws Exception {
        for (String username : new String[]{"admin", "advisor", "cashier", "parts"}) {
            JsonNode response = api(HttpMethod.GET, "/api/dashboard/summary", token(username), null,
                    HttpStatus.OK);
            assertThat(response.at("/data/orderStatusCounts").isObject())
                    .as(username + " 应能查看运营看板").isTrue();
        }
        for (String username : new String[]{"owner", "technician", "inspector"}) {
            api(HttpMethod.GET, "/api/dashboard/summary", token(username), null, HttpStatus.FORBIDDEN);
        }
    }

    @Test
    void summaryReflectsOrdersAppointmentsIncomeStockAndTechnicianWorkload() throws Exception {
        JsonNode initial = api(HttpMethod.GET, "/api/dashboard/summary", token("advisor"), null, HttpStatus.OK);
        assertThat(initial.at("/data/pendingAppointments").asLong()).isEqualTo(1);
        assertThat(initial.at("/data/monthlySettlementIncomeCents").asLong()).isZero();
        assertThat(initial.at("/data/lowStockCount").asLong()).isZero();
        assertThat(initial.at("/data/orderStatusCounts/PENDING_RECEPTION").asLong()).isZero();
        assertThat(initial.at("/data/orderStatusCounts/CANCELLED").asLong()).isZero();
        assertThat(initial.at("/data/technicianWorkload/0/technicianId").asLong()).isEqualTo(4);
        assertThat(initial.at("/data/technicianWorkload/0/totalCount").asLong()).isZero();

        long orderId = createRepairingOrder();
        createIssuedRequisition(orderId, 1, 45);
        assertThat(stock(1)).isEqualTo(5);

        JsonNode repairing = api(HttpMethod.GET, "/api/dashboard/summary", token("advisor"), null, HttpStatus.OK);
        assertThat(repairing.at("/data/orderStatusCounts/REPAIRING").asLong()).isEqualTo(1);
        assertThat(repairing.at("/data/lowStockCount").asLong()).isEqualTo(1);
        assertThat(repairing.at("/data/lowStockParts/0/id").asLong()).isEqualTo(1);
        assertThat(repairing.at("/data/lowStockParts/0/stockQuantity").asInt()).isEqualTo(5);
        assertThat(repairing.at("/data/lowStockParts/0/minStock").asInt()).isEqualTo(5);
        assertThat(repairing.at("/data/technicianWorkload/0/totalCount").asLong()).isEqualTo(1);
        assertThat(repairing.at("/data/technicianWorkload/0/activeCount").asLong()).isEqualTo(1);

        api(HttpMethod.POST, "/api/work-orders/" + orderId + "/submit-quality", token("technician"), null,
                HttpStatus.OK);
        api(HttpMethod.POST, "/api/quality-inspections", token("inspector"),
                body("orderId", orderId, "result", "PASSED", "remark", "质检通过"), HttpStatus.OK);
        JsonNode settlement = api(HttpMethod.POST, "/api/settlements", token("cashier"),
                body("orderId", orderId), HttpStatus.OK);
        long settlementId = settlement.at("/data/id").asLong();
        long totalCents = settlement.at("/data/totalAmountCents").asLong();
        api(HttpMethod.POST, "/api/settlements/" + settlementId + "/pay", token("cashier"),
                body("paymentMethod", "CASH"), HttpStatus.OK);

        JsonNode paid = api(HttpMethod.GET, "/api/dashboard/summary", token("cashier"), null, HttpStatus.OK);
        assertThat(paid.at("/data/orderStatusCounts/REPAIRING").asLong()).isZero();
        assertThat(paid.at("/data/orderStatusCounts/PENDING_DELIVERY").asLong()).isEqualTo(1);
        assertThat(paid.at("/data/monthlySettlementIncomeCents").asLong()).isEqualTo(totalCents);
        assertThat(paid.at("/data/technicianWorkload/0/activeCount").asLong()).isEqualTo(1);
    }
}
