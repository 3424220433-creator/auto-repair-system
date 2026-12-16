package com.autorepair;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class SeedDataPersistenceTest extends AbstractIntegrationTest {

    @Test
    void reapplyingSeedDoesNotRestorePermissionRemovedByAdmin() {
        jdbcTemplate.update("DELETE FROM sys_role_permission WHERE role_id = 2 AND permission_id = 15");
        assertThat(count("SELECT COUNT(*) FROM sys_role_permission WHERE role_id = 2 AND permission_id = 15"))
                .isZero();

        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.setSqlScriptEncoding("UTF-8");
        populator.addScripts(new ClassPathResource("data.sql"));
        populator.execute(Objects.requireNonNull(jdbcTemplate.getDataSource()));

        assertThat(count("SELECT COUNT(*) FROM sys_role_permission WHERE role_id = 2 AND permission_id = 15"))
                .isZero();
    }

    @Test
    void demoAppointmentUsesLocalTimestamps() {
        String created = jdbcTemplate.queryForObject(
                "SELECT created_at FROM appointment WHERE appointment_no = 'APPT-DEMO-001'", String.class);
        String expected = jdbcTemplate.queryForObject(
                "SELECT expected_time FROM appointment WHERE appointment_no = 'APPT-DEMO-001'", String.class);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime createdAt = LocalDateTime.parse(Objects.requireNonNull(created).replace(' ', 'T'));
        LocalDateTime expectedAt = LocalDateTime.parse(Objects.requireNonNull(expected).replace(' ', 'T'));
        assertThat(Duration.between(now, createdAt).abs()).isLessThan(Duration.ofMinutes(5));
        assertThat(Duration.between(now.plusDays(1), expectedAt).abs()).isLessThan(Duration.ofMinutes(5));
        for (String sql : new String[]{
                "SELECT created_at FROM sys_user WHERE username = 'admin'",
                "SELECT created_at FROM vehicle WHERE plate_number = '沪DEMO01'",
                "SELECT created_at FROM part WHERE part_no = 'PART-DEMO-001'",
                "SELECT created_at FROM inventory_transaction WHERE transaction_no = 'INIT-PART-001'"
        }) {
            String raw = jdbcTemplate.queryForObject(sql, String.class);
            LocalDateTime ts = LocalDateTime.parse(Objects.requireNonNull(raw).replace(' ', 'T'));
            assertThat(Duration.between(now, ts).abs()).isLessThan(Duration.ofMinutes(5));
        }
    }
}
