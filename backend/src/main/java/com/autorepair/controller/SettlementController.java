package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.AuditLog;
import com.autorepair.common.PageResult;
import com.autorepair.dto.PaymentRequest;
import com.autorepair.dto.SettlementCreateRequest;
import com.autorepair.service.SettlementService;
import com.autorepair.vo.SettlementResponse;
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
@RequestMapping("/api/settlements")
@RequiredArgsConstructor
public class SettlementController {
    private final SettlementService settlementService;

    @GetMapping
    @PreAuthorize("hasAuthority('settlement:read')")
    public ApiResponse<PageResult<SettlementResponse>> list(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size,
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(settlementService.list(page, size, orderId, status));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('settlement:create')")
    public ApiResponse<SettlementResponse> create(@Valid @RequestBody SettlementCreateRequest request) {
        return ApiResponse.ok(settlementService.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('settlement:read')")
    public ApiResponse<SettlementResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(settlementService.get(id));
    }

    @PostMapping("/{id}/pay")
    @PreAuthorize("hasAuthority('settlement:pay')")
    @AuditLog(module = "结算收款", action = "确认收款")
    public ApiResponse<SettlementResponse> pay(@PathVariable Long id, @Valid @RequestBody PaymentRequest request) {
        return ApiResponse.ok(settlementService.pay(id, request));
    }
}
