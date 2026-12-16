package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.entity.WorkOrder;
import com.autorepair.entity.WorkOrderAttachment;
import com.autorepair.mapper.WorkOrderAttachmentMapper;
import com.autorepair.security.LoginUser;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.AttachmentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkOrderAttachmentServiceTest {

    @Mock
    private WorkOrderAttachmentMapper attachmentMapper;

    @Mock
    private WorkOrderService workOrderService;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private ReferenceLookupService referenceLookupService;

    @InjectMocks
    private WorkOrderAttachmentService attachmentService;

    @Test
    void uploadStoresFileAndPersistsRecord() {
        WorkOrder order = new WorkOrder();
        order.setId(7L);
        order.setOwnerId(2L);
        when(workOrderService.requireOrder(7L)).thenReturn(order);
        when(referenceLookupService.enrichAttachment(any(WorkOrderAttachment.class))).thenAnswer(inv -> {
            AttachmentResponse vo = AttachmentResponse.from(inv.getArgument(0));
            vo.setUploaderName("演示服务顾问");
            return vo;
        });
        MockMultipartFile file = new MockMultipartFile("file", "damage.png", "image/png",
                "fake-png-content".getBytes());

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(4L);

            AttachmentResponse response = attachmentService.upload(7L, file);

            assertThat(response.getOrderId()).isEqualTo(7L);
            assertThat(response.getFileName()).isEqualTo("damage.png");
            assertThat(response.getContentType()).isEqualTo("image/png");
            assertThat(response.getSizeBytes()).isEqualTo(file.getSize());
            assertThat(response.getUploaderName()).isEqualTo("演示服务顾问");
            verify(fileStorageService).upload(
                    org.mockito.ArgumentMatchers.startsWith("work-orders/7/"),
                    any(), eq(file.getSize()), eq("image/png"));
            verify(attachmentMapper).insert(any(WorkOrderAttachment.class));
        }
    }

    @Test
    void listEnrichesUploaderNames() {
        WorkOrder order = new WorkOrder();
        order.setId(7L);
        when(workOrderService.requireOrder(7L)).thenReturn(order);
        WorkOrderAttachment attachment = new WorkOrderAttachment();
        attachment.setId(9L);
        attachment.setOrderId(7L);
        attachment.setFileName("brake.png");
        attachment.setUploaderId(3L);
        List<WorkOrderAttachment> rows = List.of(attachment);
        when(attachmentMapper.selectList(any())).thenReturn(rows);
        AttachmentResponse enriched = AttachmentResponse.from(attachment);
        enriched.setUploaderName("演示服务顾问");
        when(referenceLookupService.enrichAttachments(rows)).thenReturn(List.of(enriched));

        List<AttachmentResponse> result = attachmentService.list(7L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUploaderName()).isEqualTo("演示服务顾问");
        verify(referenceLookupService).enrichAttachments(rows);
    }

    @Test
    void uploadRejectsEmptyFile() {
        WorkOrder order = new WorkOrder();
        order.setId(7L);
        when(workOrderService.requireOrder(7L)).thenReturn(order);
        MockMultipartFile empty = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> attachmentService.upload(7L, empty))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("请选择要上传的附件");
        verify(attachmentMapper, never()).insert(any(WorkOrderAttachment.class));
    }

    @Test
    void uploadRejectsUnsupportedContentType() {
        WorkOrder order = new WorkOrder();
        order.setId(7L);
        when(workOrderService.requireOrder(7L)).thenReturn(order);
        MockMultipartFile file = new MockMultipartFile("file", "script.exe", "application/octet-stream",
                "x".getBytes());

        assertThatThrownBy(() -> attachmentService.upload(7L, file))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(fileStorageService, never()).upload(anyString(), any(), anyLong(), anyString());
    }

    @Test
    void uploadRejectsFileLargerThanLimit() {
        WorkOrder order = new WorkOrder();
        order.setId(7L);
        when(workOrderService.requireOrder(7L)).thenReturn(order);
        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", new byte[10 * 1024 * 1024 + 1]);

        assertThatThrownBy(() -> attachmentService.upload(7L, file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("10MB");
    }

    @Test
    void downloadUrlReturnsPresignedUrl() {
        WorkOrder order = new WorkOrder();
        order.setId(7L);
        when(workOrderService.requireOrder(7L)).thenReturn(order);
        WorkOrderAttachment attachment = new WorkOrderAttachment();
        attachment.setId(3L);
        attachment.setOrderId(7L);
        attachment.setObjectKey("work-orders/7/a.png");
        when(attachmentMapper.selectById(3L)).thenReturn(attachment);
        when(fileStorageService.presignedGetUrl("work-orders/7/a.png")).thenReturn("http://minio/presigned");

        assertThat(attachmentService.downloadUrl(7L, 3L)).isEqualTo("http://minio/presigned");
    }

    @Test
    void downloadUrlRejectsAttachmentOfAnotherOrder() {
        WorkOrder order = new WorkOrder();
        order.setId(7L);
        when(workOrderService.requireOrder(7L)).thenReturn(order);
        WorkOrderAttachment attachment = new WorkOrderAttachment();
        attachment.setId(3L);
        attachment.setOrderId(8L);
        when(attachmentMapper.selectById(3L)).thenReturn(attachment);

        assertThatThrownBy(() -> attachmentService.downloadUrl(7L, 3L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("附件不存在");
    }

    @Test
    void deleteRejectsNonUploaderWithoutAdminRole() {
        WorkOrder order = new WorkOrder();
        order.setId(7L);
        when(workOrderService.requireOrder(7L)).thenReturn(order);
        WorkOrderAttachment attachment = new WorkOrderAttachment();
        attachment.setId(3L);
        attachment.setOrderId(7L);
        attachment.setUploaderId(4L);
        attachment.setObjectKey("work-orders/7/a.png");
        when(attachmentMapper.selectById(3L)).thenReturn(attachment);
        LoginUser current = mock(LoginUser.class);
        when(current.getUserId()).thenReturn(6L);
        when(current.hasRole("ADMIN")).thenReturn(false);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUser).thenReturn(current);

            assertThatThrownBy(() -> attachmentService.delete(7L, 3L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("只能删除自己上传的附件");
            verify(fileStorageService, never()).delete(anyString());
        }
    }
}
