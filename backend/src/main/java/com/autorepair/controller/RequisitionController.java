package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.AuditLog;
import com.autorepair.common.PageResult;
import com.autorepair.dto.RequisitionCreateRequest;
import com.autorepair.dto.RequisitionReturnRequest;
import com.autorepair.service.RequisitionService;
import com.autorepair.vo.RequisitionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/requisitions")
@RequiredArgsConstructor
public class RequisitionController {
    private final RequisitionService requisitionService;

    @GetMapping
    @PreAuthorize("hasAuthority('requisition:read')")
    public ApiResponse<PageResult<RequisitionResponse>> list(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size,
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(requisitionService.list(page, size, orderId, status));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('requisition:create')")
    public ApiResponse<RequisitionResponse> create(@Valid @RequestBody RequisitionCreateRequest request) {
        return ApiResponse.ok(requisitionService.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('requisition:read')")
    public ApiResponse<RequisitionResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(requisitionService.get(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('requisition:cancel')")
    public ApiResponse<RequisitionResponse> cancel(@PathVariable Long id) {
        return ApiResponse.ok(requisitionService.cancel(id));
    }

    @PostMapping("/{id}/issue")
    @PreAuthorize("hasAuthority('requisition:issue')")
    @AuditLog(module = "配件领料", action = "确认发料")
    public ApiResponse<RequisitionResponse> issue(@PathVariable Long id) {
        return ApiResponse.ok(requisitionService.issue(id));
    }

    @PostMapping("/{id}/return")
    @PreAuthorize("hasAuthority('requisition:return')")
    @AuditLog(module = "配件领料", action = "配件退料")
    public ApiResponse<RequisitionResponse> returnParts(@PathVariable Long id,
                                                         @Valid @RequestBody RequisitionReturnRequest request) {
        return ApiResponse.ok(requisitionService.returnParts(id, request));
    }
}
