package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.AuditLog;
import com.autorepair.dto.AiPrecheckRequest;
import com.autorepair.service.AiAssistantService;
import com.autorepair.vo.AiOrderSummaryResponse;
import com.autorepair.vo.AiPrecheckResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiAssistantController {
    private final AiAssistantService aiAssistantService;

    @PostMapping("/precheck")
    @PreAuthorize("hasAnyAuthority('appointment:create','work-order:create','work-order:quote')")
    @AuditLog(module = "AI辅助", action = "故障智能预检")
    public ApiResponse<AiPrecheckResponse> precheck(@Valid @RequestBody AiPrecheckRequest request) {
        return ApiResponse.ok(aiAssistantService.precheck(request));
    }

    @GetMapping("/work-orders/{orderId}/summary")
    @PreAuthorize("hasAuthority('work-order:read')")
    @AuditLog(module = "AI辅助", action = "生成工单摘要")
    public ApiResponse<AiOrderSummaryResponse> summarizeWorkOrder(@PathVariable Long orderId) {
        return ApiResponse.ok(aiAssistantService.summarizeWorkOrder(orderId));
    }
}
