package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WorkOrderManagementIntegrationTest extends AbstractIntegrationTest {

    @Test
    void workOrderCrudSupportsPagingFilteringLogsAndStateRestrictions() throws Exception {
        JsonNode first = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", 1, "problemDescription", "第一工单", "technicianId", 4), HttpStatus.OK);
        long firstId = first.at("/data/id").asLong();
        JsonNode second = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", 1, "problemDescription", "第二工单"), HttpStatus.OK);
        long secondId = second.at("/data/id").asLong();
        String secondOrderNo = second.at("/data/orderNo").asText();

        JsonNode updated = api(HttpMethod.PUT, "/api/work-orders/" + secondId, token("advisor"),
                body("problemDescription", "第二工单已更新"), HttpStatus.OK);
        assertThat(updated.at("/data/problemDescription").asText()).isEqualTo("第二工单已更新");
        JsonNode pageOne = api(HttpMethod.GET,
                "/api/work-orders?status=PENDING_RECEPTION&keyword=WO-&page=1&size=1", token("advisor"), null,
                HttpStatus.OK);
        assertThat(pageOne.at("/data/total").asLong()).isEqualTo(2);
        assertThat(pageOne.at("/data/records").size()).isEqualTo(1);
        JsonNode pageTwo = api(HttpMethod.GET,
                "/api/work-orders?status=PENDING_RECEPTION&keyword=WO-&page=2&size=1", token("advisor"), null,
                HttpStatus.OK);
        assertThat(pageTwo.at("/data/records").size()).isEqualTo(1);
        assertThat(pageTwo.at("/data/records/0/id").asLong())
                .isNotEqualTo(pageOne.at("/data/records/0/id").asLong());
        JsonNode exact = api(HttpMethod.GET, "/api/work-orders?keyword=" + secondOrderNo,
                token("advisor"), null, HttpStatus.OK);
        assertThat(exact.at("/data/total").asLong()).isEqualTo(1);
        assertThat(exact.at("/data/records/0/id").asLong()).isEqualTo(secondId);

        JsonNode items = api(HttpMethod.GET, "/api/work-orders/" + secondId + "/items", token("advisor"),
                null, HttpStatus.OK);
        assertThat(items.at("/data").size()).isZero();
        JsonNode logs = api(HttpMethod.GET, "/api/work-orders/" + secondId + "/logs", token("advisor"),
                null, HttpStatus.OK);
        assertThat(logs.at("/data/0/action").asText()).isEqualTo("CREATE");

        api(HttpMethod.POST, "/api/work-orders/" + secondId + "/reception", token("advisor"), null,
                HttpStatus.OK);
        JsonNode updateAfterReception = api(HttpMethod.PUT, "/api/work-orders/" + secondId, token("advisor"),
                body("problemDescription", "接车后不允许修改"), HttpStatus.CONFLICT);
        JsonNode deleteAfterReception = api(HttpMethod.DELETE, "/api/work-orders/" + secondId,
                token("advisor"), null, HttpStatus.CONFLICT);
        assertThat(updateAfterReception.path("message").asText()).contains("INSPECTING");
        assertThat(deleteAfterReception.path("message").asText()).contains("INSPECTING");

        api(HttpMethod.DELETE, "/api/work-orders/" + firstId, token("advisor"), null, HttpStatus.OK);
        api(HttpMethod.GET, "/api/work-orders/" + firstId, token("advisor"), null, HttpStatus.NOT_FOUND);
        assertThat(count("SELECT COUNT(*) FROM work_order_log WHERE order_id = ?", firstId)).isZero();
    }

    @Test
    void quoteRequiresValidTechnicianAndOnlyOwningCustomerCanConfirm() throws Exception {
        JsonNode created = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", 1, "problemDescription", "报价权限测试"), HttpStatus.OK);
        long orderId = created.at("/data/id").asLong();
        api(HttpMethod.POST, "/api/work-orders/" + orderId + "/reception", token("advisor"), null,
                HttpStatus.OK);

        JsonNode noTechnician = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/quote",
                token("advisor"), body("inspectionResult", "检测", "items",
                        List.of(repairItem("维修", 1, 1000))), HttpStatus.CONFLICT);
        assertThat(noTechnician.path("message").asText()).isEqualTo("提交报价前必须指派技师");
        JsonNode notTechnician = api(HttpMethod.PUT, "/api/work-orders/" + orderId + "/technician",
                token("advisor"), body("technicianId", 2), HttpStatus.BAD_REQUEST);
        assertThat(notTechnician.path("message").asText()).isEqualTo("所选用户不是维修技师");
        JsonNode assigned = api(HttpMethod.PUT, "/api/work-orders/" + orderId + "/technician",
                token("advisor"), body("technicianId", 4), HttpStatus.OK);
        assertThat(assigned.at("/data/technicianId").asLong()).isEqualTo(4);

        JsonNode quote = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/quote", token("advisor"),
                body("inspectionResult", "检测完成", "items", List.of(repairItem("维修", 1, 1200),
                        repairItem("检查", 2, 300))), HttpStatus.OK);
        assertThat(quote.at("/data/quoteTotalCents").asLong()).isEqualTo(1800);
        JsonNode items = api(HttpMethod.GET, "/api/work-orders/" + orderId + "/items", token("owner"),
                null, HttpStatus.OK);
        assertThat(items.at("/data").size()).isEqualTo(2);
        assertThat(items.at("/data/1/amountCents").asLong()).isEqualTo(600);

        String otherOwner = registerAndLogin("quote_other", "Passw0rd");
        JsonNode otherConfirm = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/confirm-quote",
                otherOwner, null, HttpStatus.FORBIDDEN);
        JsonNode otherRead = api(HttpMethod.GET, "/api/work-orders/" + orderId, otherOwner, null,
                HttpStatus.FORBIDDEN);
        assertThat(otherConfirm.path("message").asText()).isEqualTo("只能操作自己的报价和工单");
        assertThat(otherRead.path("message").asText()).isEqualTo("不能访问其他车主的工单");
        assertThat(orderStatus(orderId)).isEqualTo("QUOTE_PENDING");

        JsonNode confirmed = api(HttpMethod.POST, "/api/work-orders/" + orderId + "/confirm-quote",
                token("owner"), null, HttpStatus.OK);
        assertThat(confirmed.at("/data/status").asText()).isEqualTo("REPAIRING");
        assertThat(confirmed.at("/data/quoteConfirmedAt").isNull()).isFalse();
    }

    @Test
    void technicianSeesOnlyAssignedOrdersAndCannotOperateAnotherTechniciansOrder() throws Exception {
        long assignedOrder = createRepairingOrder();
        JsonNode unassigned = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", 1, "problemDescription", "未分配工单"), HttpStatus.OK);
        long unassignedOrder = unassigned.at("/data/id").asLong();

        JsonNode technicianList = api(HttpMethod.GET, "/api/work-orders?page=1&size=10",
                token("technician"), null, HttpStatus.OK);
        assertThat(technicianList.at("/data/total").asLong()).isEqualTo(1);
        assertThat(technicianList.at("/data/records/0/id").asLong()).isEqualTo(assignedOrder);
        JsonNode forbiddenRead = api(HttpMethod.GET, "/api/work-orders/" + unassignedOrder,
                token("technician"), null, HttpStatus.FORBIDDEN);
        assertThat(forbiddenRead.path("message").asText()).isEqualTo("不能访问未分配给自己的工单");

        JsonNode secondTechnician = api(HttpMethod.POST, "/api/users", token("admin"),
                body("username", "technician_two", "password", "Tech1234", "realName", "第二技师",
                        "roleIds", List.of(4)), HttpStatus.OK);
        assertThat(secondTechnician.at("/data/roleCodes").toString()).contains("TECHNICIAN");
        String secondToken = login("technician_two", "Tech1234");
        JsonNode forbiddenNote = api(HttpMethod.POST, "/api/work-orders/" + assignedOrder + "/repair-notes",
                secondToken, body("reason", "越权维修备注"), HttpStatus.FORBIDDEN);
        assertThat(forbiddenNote.path("message").asText()).isEqualTo("只能操作分配给自己的维修工单");
        assertThat(count("SELECT COUNT(*) FROM work_order_log WHERE order_id = ? AND action = 'REPAIR_NOTE'",
                assignedOrder)).isZero();
    }

    @Test
    void workOrderRejectsInvalidStatusUnknownVehicleAndEmptyQuote() throws Exception {
        JsonNode badStatus = api(HttpMethod.GET, "/api/work-orders?status=UNKNOWN", token("advisor"),
                null, HttpStatus.BAD_REQUEST);
        JsonNode unknownVehicle = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", 9999, "problemDescription", "不存在车辆"), HttpStatus.NOT_FOUND);
        JsonNode emptyQuoteItems = api(HttpMethod.POST, "/api/work-orders/1/quote", token("advisor"),
                body("inspectionResult", "检测", "items", List.of()), HttpStatus.BAD_REQUEST);

        assertThat(badStatus.path("message").asText()).isEqualTo("无效的工单状态");
        assertThat(unknownVehicle.path("message").asText()).isEqualTo("车辆不存在");
        assertThat(emptyQuoteItems.path("message").asText()).contains("items");
        assertThat(count("SELECT COUNT(*) FROM repair_order")).isZero();
    }

    @Test
    void multiRoleAccountsGetUnionOfOwnerAndTechnicianScopes() throws Exception {
        JsonNode multiUser = api(HttpMethod.POST, "/api/users", token("admin"),
                body("username", "owner_technician", "password", "Passw0rd", "realName", "多角色技师",
                        "roleIds", List.of(2, 4)), HttpStatus.OK);
        long multiUserId = multiUser.at("/data/id").asLong();
        String multiToken = login("owner_technician", "Passw0rd");

        JsonNode vehicle = api(HttpMethod.POST, "/api/vehicles", multiToken,
                body("plateNumber", "沪MULTI01", "vin", "VINMULTI0000000001", "brand", "测试品牌",
                        "model", "测试车型", "modelYear", 2024, "mileage", 1000), HttpStatus.OK);
        long multiVehicleId = vehicle.at("/data/id").asLong();

        JsonNode ownOrder = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", multiVehicleId, "problemDescription", "多角色自有车工单"), HttpStatus.OK);
        long ownOrderId = ownOrder.at("/data/id").asLong();
        JsonNode assignedOrder = api(HttpMethod.POST, "/api/work-orders", token("advisor"),
                body("vehicleId", 1, "problemDescription", "多角色被指派工单", "technicianId", multiUserId),
                HttpStatus.OK);
        long assignedOrderId = assignedOrder.at("/data/id").asLong();

        JsonNode list = api(HttpMethod.GET, "/api/work-orders?page=1&size=10", multiToken, null, HttpStatus.OK);
        assertThat(list.at("/data/total").asLong()).isEqualTo(2);
        assertThat(list.at("/data/records/0/id").asLong()).isIn(ownOrderId, assignedOrderId);
        assertThat(list.at("/data/records/1/id").asLong()).isIn(ownOrderId, assignedOrderId);
        api(HttpMethod.GET, "/api/work-orders/" + assignedOrderId, multiToken, null, HttpStatus.OK);

        JsonNode adminOwner = api(HttpMethod.POST, "/api/users", token("admin"),
                body("username", "admin_owner", "password", "Passw0rd", "realName", "管理员兼车主",
                        "roleIds", List.of(1, 2)), HttpStatus.OK);
        assertThat(adminOwner.at("/data/roleCodes").toString()).contains("ADMIN", "OWNER");
        String adminOwnerToken = login("admin_owner", "Passw0rd");
        JsonNode adminList = api(HttpMethod.GET, "/api/work-orders?page=1&size=10", adminOwnerToken, null,
                HttpStatus.OK);
        assertThat(adminList.at("/data/total").asLong()).isEqualTo(2);
    }
}
