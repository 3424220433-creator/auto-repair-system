package com.autorepair.vo;

import com.autorepair.entity.WorkOrderAttachment;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class AttachmentResponse {
    private Long id;
    private Long orderId;
    private String fileName;
    private String contentType;
    private Long sizeBytes;
    private Long uploaderId;
    private String uploaderName;
    private LocalDateTime createdAt;

    public static AttachmentResponse from(WorkOrderAttachment attachment) {
        return new AttachmentResponse(attachment.getId(), attachment.getOrderId(), attachment.getFileName(),
                attachment.getContentType(), attachment.getSizeBytes(), attachment.getUploaderId(), null,
                attachment.getCreatedAt());
    }
}
