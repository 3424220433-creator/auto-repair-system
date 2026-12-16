package com.autorepair.service;

import com.autorepair.common.BusinessException;
import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * MinIO 对象存储封装。未启用（app.minio.enabled=false）或客户端缺失时统一抛出 503，
 * 由调用方决定是否降级，避免任何外部服务依赖影响主体业务与测试。
 */
@Slf4j
@Service
public class FileStorageService {
    private final MinioClient minioClient;
    private final MinioClient presignClient;
    private final boolean enabled;
    private final String bucket;
    private final int presignExpirySeconds;
    private volatile boolean bucketReady;

    FileStorageService(ObjectProvider<MinioClient> minioClientProvider,
                       boolean enabled,
                       String bucket,
                       int presignExpirySeconds) {
        this(minioClientProvider, null, enabled, bucket, presignExpirySeconds);
    }

    @Autowired
    public FileStorageService(@Qualifier("minioClient") ObjectProvider<MinioClient> minioClientProvider,
                              @Qualifier("minioPresignClient") ObjectProvider<MinioClient> presignClientProvider,
                              @Value("${app.minio.enabled:false}") boolean enabled,
                              @Value("${app.minio.bucket:auto-repair}") String bucket,
                              @Value("${app.minio.presign-expiry-seconds:900}") int presignExpirySeconds) {
        this.minioClient = minioClientProvider == null ? null : minioClientProvider.getIfAvailable();
        MinioClient presign = presignClientProvider == null ? null : presignClientProvider.getIfAvailable();
        this.presignClient = presign != null ? presign : this.minioClient;
        this.enabled = enabled;
        this.bucket = bucket;
        this.presignExpirySeconds = presignExpirySeconds;
        this.bucketReady = false;
    }

    public boolean isEnabled() {
        return enabled && minioClient != null;
    }

    public void upload(String objectKey, InputStream stream, long size, String contentType) {
        requireEnabled();
        ensureBucket();
        try {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(stream, size, -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception ex) {
            throw storageFailure("附件上传失败，请稍后重试", ex);
        }
    }

    public String presignedGetUrl(String objectKey) {
        requireEnabled();
        try {
            return presignClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucket)
                    .object(objectKey)
                    .expiry(presignExpirySeconds, TimeUnit.SECONDS)
                    .build());
        } catch (Exception ex) {
            throw storageFailure("附件访问地址生成失败，请稍后重试", ex);
        }
    }

    public void delete(String objectKey) {
        requireEnabled();
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .build());
        } catch (Exception ex) {
            throw storageFailure("附件删除失败，请稍后重试", ex);
        }
    }

    private void ensureBucket() {
        if (bucketReady) {
            return;
        }
        synchronized (this) {
            if (bucketReady) {
                return;
            }
            try {
                boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
                if (!exists) {
                    minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                }
                bucketReady = true;
            } catch (Exception ex) {
                throw storageFailure("对象存储初始化失败，请检查 MinIO 配置", ex);
            }
        }
    }

    private void requireEnabled() {
        if (!isEnabled()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                    "附件存储未启用，请配置 MINIO_ENABLED=true 并启动 MinIO 服务");
        }
    }

    private BusinessException storageFailure(String message, Exception ex) {
        if (ex instanceof InterruptedException) {
            Thread.currentThread().interrupt();
        }
        log.warn("{}：{}", message, ex.getMessage());
        return new BusinessException(HttpStatus.BAD_GATEWAY, message);
    }
}
