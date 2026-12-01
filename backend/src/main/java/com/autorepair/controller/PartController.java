package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.PageResult;
import com.autorepair.dto.PartRequest;
import com.autorepair.dto.StockInRequest;
import com.autorepair.service.PartService;
import com.autorepair.vo.PartResponse;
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

@Validated
@RestController
@RequestMapping("/api/parts")
@RequiredArgsConstructor
public class PartController {
    private final PartService partService;

    @GetMapping
    @PreAuthorize("hasAuthority('part:read')")
    public ApiResponse<PageResult<PartResponse>> list(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean enabled) {
        return ApiResponse.ok(partService.list(page, size, keyword, enabled));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('part:read')")
    public ApiResponse<PartResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(partService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('part:create')")
    public ApiResponse<PartResponse> create(@Valid @RequestBody PartRequest request) {
        return ApiResponse.ok(partService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('part:update')")
    public ApiResponse<PartResponse> update(@PathVariable Long id, @Valid @RequestBody PartRequest request) {
        return ApiResponse.ok(partService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('part:delete')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        partService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/stock-in")
    @PreAuthorize("hasAuthority('part:stock-in')")
    public ApiResponse<PartResponse> stockIn(@PathVariable Long id, @Valid @RequestBody StockInRequest request) {
        return ApiResponse.ok(partService.stockIn(id, request));
    }
}
