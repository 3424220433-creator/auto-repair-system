package com.autorepair;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class VehicleAndAppointmentIntegrationTest extends AbstractIntegrationTest {

    @Test
    void ownerVehicleCrudSupportsOwnershipPaginationAndPlateFiltering() throws Exception {
        String ownerToken = registerAndLogin("vehicle_owner", "Passw0rd");
        long ownerId = jdbcTemplate.queryForObject(
                "SELECT id FROM sys_user WHERE username = 'vehicle_owner'", Long.class);

        JsonNode first = api(HttpMethod.POST, "/api/vehicles", ownerToken,
                body("ownerId", 999, "plateNumber", "TEST-A001", "vin", "VIN-TEST-A001",
                        "brand", "测试品牌", "model", "A型", "modelYear", 2024, "mileage", 1000), HttpStatus.OK);
        long firstId = first.at("/data/id").asLong();
        assertThat(first.at("/data/ownerId").asLong()).isEqualTo(ownerId);
        JsonNode second = api(HttpMethod.POST, "/api/vehicles", ownerToken,
                body("plateNumber", "TEST-A002", "brand", "测试品牌", "model", "A型", "mileage", 2000),
                HttpStatus.OK);
        long secondId = second.at("/data/id").asLong();
        JsonNode third = api(HttpMethod.POST, "/api/vehicles", ownerToken,
                body("plateNumber", "TEST-B003", "brand", "测试品牌", "model", "B型", "mileage", 3000),
                HttpStatus.OK);
        long thirdId = third.at("/data/id").asLong();

        JsonNode pageOne = api(HttpMethod.GET, "/api/vehicles?plateNumber=TEST-A&page=1&size=1",
                ownerToken, null, HttpStatus.OK);
        assertThat(pageOne.at("/data/total").asLong()).isEqualTo(2);
        assertThat(pageOne.at("/data/page").asLong()).isEqualTo(1);
        assertThat(pageOne.at("/data/size").asLong()).isEqualTo(1);
        assertThat(pageOne.at("/data/records").size()).isEqualTo(1);
        JsonNode pageTwo = api(HttpMethod.GET, "/api/vehicles?plateNumber=TEST-A&page=2&size=1",
                ownerToken, null, HttpStatus.OK);
        assertThat(pageTwo.at("/data/records").size()).isEqualTo(1);
        assertThat(pageTwo.at("/data/records/0/id").asLong())
                .isNotIn(pageOne.at("/data/records/0/id").asLong());

        JsonNode updated = api(HttpMethod.PUT, "/api/vehicles/" + secondId, ownerToken,
                body("plateNumber", "TEST-A002", "brand", "更新品牌", "model", "更新车型",
                        "modelYear", 2025, "mileage", 2500), HttpStatus.OK);
        assertThat(updated.at("/data/brand").asText()).isEqualTo("更新品牌");
        assertThat(updated.at("/data/mileage").asInt()).isEqualTo(2500);
        JsonNode fetched = api(HttpMethod.GET, "/api/vehicles/" + firstId, ownerToken, null, HttpStatus.OK);
        assertThat(fetched.at("/data/vin").asText()).isEqualTo("VIN-TEST-A001");

        api(HttpMethod.DELETE, "/api/vehicles/" + thirdId, ownerToken, null, HttpStatus.OK);
        api(HttpMethod.GET, "/api/vehicles/" + thirdId, ownerToken, null, HttpStatus.NOT_FOUND);
        assertThat(count("SELECT COUNT(*) FROM vehicle WHERE owner_id = ?", ownerId)).isEqualTo(2);
    }

    @Test
    void advisorMustSupplyOwnerAndOwnerCannotUseAnotherOwnersVehicleForAppointment() throws Exception {
        JsonNode missingOwner = api(HttpMethod.POST, "/api/vehicles", token("advisor"),
                body("plateNumber", "NO-OWNER", "brand", "品牌", "model", "车型", "mileage", 0),
                HttpStatus.BAD_REQUEST);
        assertThat(missingOwner.path("message").asText()).isEqualTo("车主ID不能为空");

        String otherOwner = registerAndLogin("appointment_other", "Passw0rd");
        JsonNode create = api(HttpMethod.POST, "/api/appointments", otherOwner,
                body("vehicleId", 1, "expectedTime", LocalDateTime.now().plusDays(2).toString(),
                        "problemDescription", "试图使用他人车辆"), HttpStatus.FORBIDDEN);
        JsonNode read = api(HttpMethod.GET, "/api/appointments/1", otherOwner, null, HttpStatus.FORBIDDEN);
        JsonNode cancel = api(HttpMethod.POST, "/api/appointments/1/cancel", otherOwner, null,
                HttpStatus.FORBIDDEN);
        assertThat(create.path("message").asText()).isEqualTo("车辆不属于当前车主");
        assertThat(read.path("message").asText()).isEqualTo("不能访问其他车主的预约");
        assertThat(cancel.path("message").asText()).isEqualTo("只能操作自己的预约");
        assertThat(count("SELECT COUNT(*) FROM appointment WHERE owner_id = " +
                "(SELECT id FROM sys_user WHERE username = 'appointment_other')")).isZero();
    }

    @Test
    void appointmentAcceptConvertCreatesWorkOrderAndPreventsRepeatedTransition() throws Exception {
        JsonNode accepted = api(HttpMethod.POST, "/api/appointments/1/accept", token("advisor"), null,
                HttpStatus.OK);
        assertThat(accepted.at("/data/status").asText()).isEqualTo("ACCEPTED");

        JsonNode converted = api(HttpMethod.POST, "/api/appointments/1/convert", token("advisor"), null,
                HttpStatus.OK);
        long orderId = converted.at("/data/id").asLong();
        assertThat(orderId).isPositive();
        assertThat(converted.at("/data/appointmentId").asLong()).isEqualTo(1);
        assertThat(converted.at("/data/ownerId").asLong()).isEqualTo(2);
        assertThat(converted.at("/data/status").asText()).isEqualTo("PENDING_RECEPTION");
        assertThat(jdbcTemplate.queryForObject("SELECT status FROM appointment WHERE id = 1", String.class))
                .isEqualTo("CONVERTED");

        JsonNode logs = api(HttpMethod.GET, "/api/work-orders/" + orderId + "/logs", token("owner"), null,
                HttpStatus.OK);
        assertThat(logs.at("/data/0/action").asText()).isEqualTo("CREATE_FROM_APPOINTMENT");
        assertThat(logs.at("/data").size()).isEqualTo(1);
        JsonNode repeated = api(HttpMethod.POST, "/api/appointments/1/convert", token("advisor"), null,
                HttpStatus.CONFLICT);
        assertThat(repeated.path("message").asText()).contains("CONVERTED");
        assertThat(count("SELECT COUNT(*) FROM repair_order WHERE appointment_id = 1")).isEqualTo(1);
    }

    @Test
    void rejectedAppointmentRetainsReasonAndRejectsOwnerMutations() throws Exception {
        JsonNode rejected = api(HttpMethod.POST, "/api/appointments/1/reject", token("advisor"),
                body("reason", "该时段预约已满"), HttpStatus.OK);
        assertThat(rejected.at("/data/status").asText()).isEqualTo("REJECTED");
        assertThat(rejected.at("/data/rejectReason").asText()).isEqualTo("该时段预约已满");

        JsonNode update = api(HttpMethod.PUT, "/api/appointments/1", token("owner"),
                body("vehicleId", 1, "expectedTime", LocalDateTime.now().plusDays(3).toString(),
                        "problemDescription", "驳回后修改"), HttpStatus.CONFLICT);
        JsonNode cancel = api(HttpMethod.POST, "/api/appointments/1/cancel", token("owner"), null,
                HttpStatus.CONFLICT);
        JsonNode delete = api(HttpMethod.DELETE, "/api/appointments/1", token("owner"), null,
                HttpStatus.CONFLICT);
        assertThat(update.path("message").asText()).contains("REJECTED");
        assertThat(cancel.path("message").asText()).isEqualTo("当前预约状态不能取消");
        assertThat(delete.path("message").asText()).contains("REJECTED");
        assertThat(jdbcTemplate.queryForObject("SELECT problem_description FROM appointment WHERE id = 1",
                String.class)).contains("演示预约");
    }

    @Test
    void ownerCanCreateUpdateListAndCancelPendingAppointment() throws Exception {
        JsonNode created = api(HttpMethod.POST, "/api/appointments", token("owner"),
                body("vehicleId", 1, "expectedTime", LocalDateTime.now().plusDays(2).toString(),
                        "problemDescription", "初始故障描述"), HttpStatus.OK);
        long appointmentId = created.at("/data/id").asLong();
        assertThat(created.at("/data/status").asText()).isEqualTo("PENDING");
        assertThat(created.at("/data/appointmentNo").asText()).startsWith("APPT-");

        JsonNode updated = api(HttpMethod.PUT, "/api/appointments/" + appointmentId, token("owner"),
                body("vehicleId", 1, "expectedTime", LocalDateTime.now().plusDays(4).toString(),
                        "problemDescription", "更新故障描述"), HttpStatus.OK);
        assertThat(updated.at("/data/problemDescription").asText()).isEqualTo("更新故障描述");
        JsonNode pending = api(HttpMethod.GET, "/api/appointments?status=PENDING&page=1&size=10",
                token("owner"), null, HttpStatus.OK);
        assertThat(pending.at("/data/total").asLong()).isEqualTo(2);
        assertThat(pending.at("/data/records").toString()).contains("更新故障描述");

        JsonNode cancelled = api(HttpMethod.POST, "/api/appointments/" + appointmentId + "/cancel",
                token("owner"), null, HttpStatus.OK);
        assertThat(cancelled.at("/data/status").asText()).isEqualTo("CANCELLED");
        JsonNode cancelledList = api(HttpMethod.GET, "/api/appointments?status=CANCELLED",
                token("owner"), null, HttpStatus.OK);
        assertThat(cancelledList.at("/data/total").asLong()).isEqualTo(1);
        assertThat(cancelledList.at("/data/records/0/id").asLong()).isEqualTo(appointmentId);
    }

    @Test
    void appointmentRejectsInvalidStatusPastTimeAndBlankDescription() throws Exception {
        JsonNode invalidStatus = api(HttpMethod.GET, "/api/appointments?status=NOT_A_STATUS",
                token("owner"), null, HttpStatus.BAD_REQUEST);
        JsonNode pastTime = api(HttpMethod.POST, "/api/appointments", token("owner"),
                body("vehicleId", 1, "expectedTime", LocalDateTime.now().minusDays(1).toString(),
                        "problemDescription", "过去时间"), HttpStatus.BAD_REQUEST);
        JsonNode blankDescription = api(HttpMethod.POST, "/api/appointments", token("owner"),
                body("vehicleId", 1, "expectedTime", LocalDateTime.now().plusDays(1).toString(),
                        "problemDescription", " "), HttpStatus.BAD_REQUEST);

        assertThat(invalidStatus.path("message").asText()).isEqualTo("无效的预约状态");
        assertThat(pastTime.path("message").asText()).contains("expectedTime");
        assertThat(blankDescription.path("message").asText()).contains("problemDescription");
        assertThat(count("SELECT COUNT(*) FROM appointment")).isEqualTo(1);
    }
}
