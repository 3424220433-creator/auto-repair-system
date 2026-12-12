package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.service.WorkOrderAttachmentService;
import com.autorepair.vo.AttachmentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/work-orders/{orderId}/attachments")
@RequiredArgsConstructor
public class AttachmentController {
    private final WorkOrderAttachmentService attachmentService;

    @GetMapping
    @PreAuthorize("hasAuthority('work-order:read')")
    public ApiResponse<List<AttachmentResponse>> list(@PathVariable Long orderId) {
        return ApiResponse.ok(attachmentService.list(orderId));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('work-order:attachment')")
    public ApiResponse<AttachmentResponse> upload(@PathVariable Long orderId,
                                                  @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(attachmentService.upload(orderId, file));
    }

    @GetMapping("/{attachmentId}/url")
    @PreAuthorize("hasAuthority('work-order:read')")
    public ApiResponse<String> downloadUrl(@PathVariable Long orderId, @PathVariable Long attachmentId) {
        return ApiResponse.ok(attachmentService.downloadUrl(orderId, attachmentId));
    }

    @DeleteMapping("/{attachmentId}")
    @PreAuthorize("hasAuthority('work-order:attachment')")
    public ApiResponse<Void> delete(@PathVariable Long orderId, @PathVariable Long attachmentId) {
        attachmentService.delete(orderId, attachmentId);
        return ApiResponse.ok();
    }
}
