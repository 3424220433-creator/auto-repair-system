package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.entity.WorkOrder;
import com.autorepair.entity.WorkOrderAttachment;
import com.autorepair.mapper.WorkOrderAttachmentMapper;
import com.autorepair.security.LoginUser;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.AttachmentResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkOrderAttachmentService {
    private static final long MAX_SIZE_BYTES = 10L * 1024 * 1024;
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "application/pdf", "pdf");

    private final WorkOrderAttachmentMapper attachmentMapper;
    private final WorkOrderService workOrderService;
    private final FileStorageService fileStorageService;
    private final ReferenceLookupService referenceLookupService;

    public List<AttachmentResponse> list(Long orderId) {
        WorkOrder order = workOrderService.requireOrder(orderId);
        workOrderService.checkReadAccess(order);
        List<WorkOrderAttachment> attachments = attachmentMapper.selectList(
                new QueryWrapper<WorkOrderAttachment>().eq("order_id", orderId).orderByDesc("id"));
        return referenceLookupService.enrichAttachments(attachments);
    }

    public AttachmentResponse upload(Long orderId, MultipartFile file) {
        WorkOrder order = workOrderService.requireOrder(orderId);
        workOrderService.checkReadAccess(order);
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("请选择要上传的附件");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw BusinessException.badRequest("附件大小不能超过 10MB");
        }
        String extension = resolveExtension(file.getContentType());
        String objectKey = "work-orders/" + orderId + "/" + UUID.randomUUID() + "." + extension;
        try (InputStream stream = file.getInputStream()) {
            fileStorageService.upload(objectKey, stream, file.getSize(), file.getContentType());
        } catch (IOException ex) {
            throw BusinessException.badRequest("附件读取失败，请重新选择文件");
        }
        WorkOrderAttachment attachment = new WorkOrderAttachment();
        attachment.setOrderId(orderId);
        attachment.setFileName(displayName(file.getOriginalFilename()));
        attachment.setContentType(file.getContentType());
        attachment.setSizeBytes(file.getSize());
        attachment.setObjectKey(objectKey);
        attachment.setUploaderId(SecurityUtils.currentUserId());
        attachmentMapper.insert(attachment);
        return referenceLookupService.enrichAttachment(attachment);
    }

    public String downloadUrl(Long orderId, Long attachmentId) {
        WorkOrder order = workOrderService.requireOrder(orderId);
        workOrderService.checkReadAccess(order);
        WorkOrderAttachment attachment = requireAttachment(orderId, attachmentId);
        return fileStorageService.presignedGetUrl(attachment.getObjectKey());
    }

    public void delete(Long orderId, Long attachmentId) {
        WorkOrder order = workOrderService.requireOrder(orderId);
        workOrderService.checkReadAccess(order);
        WorkOrderAttachment attachment = requireAttachment(orderId, attachmentId);
        LoginUser current = SecurityUtils.currentUser();
        if (!current.hasRole("ADMIN") && !current.getUserId().equals(attachment.getUploaderId())) {
            throw BusinessException.forbidden("只能删除自己上传的附件");
        }
        fileStorageService.delete(attachment.getObjectKey());
        attachmentMapper.deleteById(attachment.getId());
    }

    private WorkOrderAttachment requireAttachment(Long orderId, Long attachmentId) {
        WorkOrderAttachment attachment = attachmentMapper.selectById(attachmentId);
        if (attachment == null || !orderId.equals(attachment.getOrderId())) {
            throw BusinessException.notFound("附件不存在");
        }
        return attachment;
    }

    private String resolveExtension(String contentType) {
        String type = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        String extension = ALLOWED_TYPES.get(type);
        if (extension == null) {
            throw BusinessException.badRequest("仅支持 JPG、PNG、WEBP 图片或 PDF 附件");
        }
        return extension;
    }

    private String displayName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "未命名附件";
        }
        String name = originalFilename.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        return slash > -1 ? name.substring(slash + 1) : name;
    }
}
