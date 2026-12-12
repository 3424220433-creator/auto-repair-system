package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.AuditLog;
import com.autorepair.common.PageResult;
import com.autorepair.dto.AssignTechnicianRequest;
import com.autorepair.dto.QuoteRequest;
import com.autorepair.dto.ReasonRequest;
import com.autorepair.dto.WorkOrderCreateRequest;
import com.autorepair.dto.WorkOrderUpdateRequest;
import com.autorepair.service.WorkOrderService;
import com.autorepair.vo.RepairItemResponse;
import com.autorepair.vo.WorkOrderLogResponse;
import com.autorepair.vo.WorkOrderResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {
    private final WorkOrderService workOrderService;

    @GetMapping
    @PreAuthorize("hasAuthority('work-order:read')")
    public ApiResponse<PageResult<WorkOrderResponse>> list(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(workOrderService.list(page, size, status, keyword));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('work-order:create')")
    public ApiResponse<WorkOrderResponse> create(@Valid @RequestBody WorkOrderCreateRequest request) {
        return ApiResponse.ok(workOrderService.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('work-order:read')")
    public ApiResponse<WorkOrderResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(workOrderService.get(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('work-order:update')")
    public ApiResponse<WorkOrderResponse> update(@PathVariable Long id,
                                                  @Valid @RequestBody WorkOrderUpdateRequest request) {
        return ApiResponse.ok(workOrderService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('work-order:delete')")
    @AuditLog(module = "工单管理", action = "删除工单")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        workOrderService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/reception")
    @PreAuthorize("hasAuthority('work-order:reception')")
    public ApiResponse<WorkOrderResponse> reception(@PathVariable Long id) {
        return ApiResponse.ok(workOrderService.reception(id));
    }

    @PutMapping("/{id}/technician")
    @PreAuthorize("hasAuthority('work-order:assign')")
    public ApiResponse<WorkOrderResponse> assign(@PathVariable Long id,
                                                  @Valid @RequestBody AssignTechnicianRequest request) {
        return ApiResponse.ok(workOrderService.assignTechnician(id, request));
    }

    @PostMapping("/{id}/quote")
    @PreAuthorize("hasAuthority('work-order:quote')")
    public ApiResponse<WorkOrderResponse> quote(@PathVariable Long id, @Valid @RequestBody QuoteRequest request) {
        return ApiResponse.ok(workOrderService.submitQuote(id, request));
    }

    @PostMapping("/{id}/confirm-quote")
    @PreAuthorize("hasAuthority('work-order:confirm-quote')")
    public ApiResponse<WorkOrderResponse> confirm(@PathVariable Long id) {
        return ApiResponse.ok(workOrderService.confirmQuote(id));
    }

    @PostMapping("/{id}/reject-quote")
    @PreAuthorize("hasAuthority('work-order:reject-quote')")
    public ApiResponse<WorkOrderResponse> reject(@PathVariable Long id, @Valid @RequestBody ReasonRequest request) {
        return ApiResponse.ok(workOrderService.rejectQuote(id, request));
    }

    @PostMapping("/{id}/repair-notes")
    @PreAuthorize("hasAuthority('work-order:repair')")
    public ApiResponse<WorkOrderResponse> repairNote(@PathVariable Long id, @Valid @RequestBody ReasonRequest request) {
        return ApiResponse.ok(workOrderService.addRepairNote(id, request));
    }

    @PostMapping("/{id}/submit-quality")
    @PreAuthorize("hasAuthority('work-order:submit-quality')")
    public ApiResponse<WorkOrderResponse> submitQuality(@PathVariable Long id) {
        return ApiResponse.ok(workOrderService.submitQuality(id));
    }

    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasAuthority('work-order:deliver')")
    @AuditLog(module = "工单管理", action = "确认交车")
    public ApiResponse<WorkOrderResponse> deliver(@PathVariable Long id) {
        return ApiResponse.ok(workOrderService.deliver(id));
    }

    @GetMapping("/{id}/items")
    @PreAuthorize("hasAuthority('work-order:read')")
    public ApiResponse<List<RepairItemResponse>> items(@PathVariable Long id) {
        return ApiResponse.ok(workOrderService.getItems(id));
    }

    @GetMapping("/{id}/logs")
    @PreAuthorize("hasAuthority('work-order-log:read')")
    public ApiResponse<List<WorkOrderLogResponse>> logs(@PathVariable Long id) {
        return ApiResponse.ok(workOrderService.getLogs(id));
    }
}
