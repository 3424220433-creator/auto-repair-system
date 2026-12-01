package com.autorepair;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@MapperScan("com.autorepair.mapper")
public class AutoRepairApplication {
    public static void main(String[] args) {
        ensureDatabaseDirectory();
        SpringApplication.run(AutoRepairApplication.class, args);
    }

    private static void ensureDatabaseDirectory() {
        String databasePath = System.getenv().getOrDefault("AUTO_REPAIR_DB_PATH", "./data/autorepair.db");
        if (databasePath.isBlank() || databasePath.contains(":memory:") || databasePath.contains("mode=memory")) {
            return;
        }
        Path parent = Paths.get(databasePath).toAbsolutePath().getParent();
        if (parent == null) {
            return;
        }
        try {
            Files.createDirectories(parent);
        } catch (IOException ex) {
            throw new IllegalStateException("无法创建数据库目录: " + parent, ex);
        }
    }
}
