package com.autorepair.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 仅当 app.minio.enabled=true 时才创建 MinIO 客户端，
 * 本地开发与自动化测试无需启动对象存储即可运行主流程。
 */
@Configuration
public class MinioConfig {

    @Bean
    @ConditionalOnProperty(name = "app.minio.enabled", havingValue = "true")
    public MinioClient minioClient(@Value("${app.minio.endpoint}") String endpoint,
                                   @Value("${app.minio.access-key}") String accessKey,
                                   @Value("${app.minio.secret-key}") String secretKey) {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }
}
