package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.PageResult;
import com.autorepair.service.PartService;
import com.autorepair.vo.InventoryTransactionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/inventory-transactions")
@RequiredArgsConstructor
public class InventoryController {
    private final PartService partService;

    @GetMapping
    @PreAuthorize("hasAuthority('inventory:read')")
    public ApiResponse<PageResult<InventoryTransactionResponse>> list(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size,
            @RequestParam(required = false) Long partId) {
        return ApiResponse.ok(partService.transactions(page, size, partId));
    }
}
