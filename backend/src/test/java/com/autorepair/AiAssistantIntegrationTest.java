package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class AiAssistantIntegrationTest extends AbstractIntegrationTest {

    @Test
    void enforcesPermissionsAndServesPrecheckAndOrderSummary() throws Exception {
        // Anonymous request rejected
        api(HttpMethod.POST, "/api/ai/precheck", null,
                body("problemDescription", "刹车异响"), HttpStatus.UNAUTHORIZED);

        // Authorized owner precheck with own vehicle (id=1) matches brake part
        JsonNode precheck = api(HttpMethod.POST, "/api/ai/precheck", token("owner"),
                body("vehicleId", 1, "problemDescription", "踩刹车制动时有异响"), HttpStatus.OK);
        assertThat(precheck.at("/data/category").asText()).isEqualTo("制动与安全系统");
        assertThat(precheck.at("/data/suggestedChecks")).isNotEmpty();
        assertThat(precheck.at("/data/recommendedParts").toString()).contains("演示制动片");

        // Cross-owner precheck on vehicle 1 is blocked (403)
        String otherOwnerToken = registerAndLogin("ai_other_owner", "OwnerPass123!");
        api(HttpMethod.POST, "/api/ai/precheck", otherOwnerToken,
                body("vehicleId", 1, "problemDescription", "刹车异响"), HttpStatus.FORBIDDEN);

        // Create an order assigned to technician #4
        long assignedOrderId = createRepairingOrder();

        // Owner & advisor can summarize assignedOrderId
        JsonNode ownerSummary = api(HttpMethod.GET, "/api/ai/work-orders/" + assignedOrderId + "/summary",
                token("owner"), null, HttpStatus.OK);
        assertThat(ownerSummary.at("/data/orderId").asLong()).isEqualTo(assignedOrderId);
        assertThat(ownerSummary.at("/data/costBreakdown").asText()).contains("100.00");

        // Unassigned order created without technicianId
        long unassignedOrderId = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", 1, "problemDescription", "电瓶亏电检查"), HttpStatus.OK)
                .at("/data/id").asLong();

        // Cross-owner & unassigned technician are both blocked (403)
        api(HttpMethod.GET, "/api/ai/work-orders/" + assignedOrderId + "/summary",
                otherOwnerToken, null, HttpStatus.FORBIDDEN);
        api(HttpMethod.GET, "/api/ai/work-orders/" + unassignedOrderId + "/summary",
                token("technician"), null, HttpStatus.FORBIDDEN);
    }
}
