package com.autorepair.service;

import com.autorepair.common.BusinessException;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileStorageServiceTest {

    @Mock
    private MinioClient minioClient;

    @Mock
    private ObjectProvider<MinioClient> clientProvider;

    @Test
    void uploadStoresObjectThroughMinioClient() throws Exception {
        when(clientProvider.getIfAvailable()).thenReturn(minioClient);
        when(minioClient.bucketExists(any())).thenReturn(true);
        FileStorageService service = new FileStorageService(clientProvider, true, "auto-repair", 900);

        service.upload("work-orders/1/demo.png", stream("hello"), 5, "image/png");

        assertThat(service.isEnabled()).isTrue();
        verify(minioClient).putObject(any(PutObjectArgs.class));
    }

    @Test
    void uploadRejectedWhenStorageDisabled() {
        when(clientProvider.getIfAvailable()).thenReturn(null);
        FileStorageService service = new FileStorageService(clientProvider, true, "auto-repair", 900);

        assertThat(service.isEnabled()).isFalse();
        assertThatThrownBy(() -> service.upload("k", stream("x"), 1, "image/png"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void uploadRejectedWhenFlagDisabledEvenIfClientExists() {
        when(clientProvider.getIfAvailable()).thenReturn(minioClient);
        FileStorageService service = new FileStorageService(clientProvider, false, "auto-repair", 900);

        assertThatThrownBy(() -> service.upload("k", stream("x"), 1, "image/png"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void presignedUrlUsesPublicEndpointOfflineWithoutNetworkCall() {
        when(clientProvider.getIfAvailable()).thenReturn(minioClient);
        MinioClient publicPresign = MinioClient.builder()
                .endpoint("http://localhost:9000")
                .region("us-east-1")
                .credentials("demo-access", "demo-secret-123")
                .build();
        @SuppressWarnings("unchecked")
        ObjectProvider<MinioClient> presignProvider = org.mockito.Mockito.mock(ObjectProvider.class);
        when(presignProvider.getIfAvailable()).thenReturn(publicPresign);
        FileStorageService service = new FileStorageService(clientProvider, presignProvider, true, "auto-repair", 900);

        String url = service.presignedGetUrl("work-orders/1/demo.png");

        assertThat(url).startsWith("http://localhost:9000/auto-repair/work-orders/1/demo.png?");
        assertThat(url).contains("X-Amz-Signature=");
    }

    private ByteArrayInputStream stream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
