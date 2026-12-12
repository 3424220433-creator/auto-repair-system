package com.autorepair;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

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
}
