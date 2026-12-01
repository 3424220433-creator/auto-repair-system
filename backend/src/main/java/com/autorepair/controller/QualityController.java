package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.PageResult;
import com.autorepair.dto.QualityInspectionRequest;
import com.autorepair.service.QualityService;
import com.autorepair.vo.QualityInspectionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/quality-inspections")
@RequiredArgsConstructor
public class QualityController {
    private final QualityService qualityService;

    @GetMapping
    @PreAuthorize("hasAuthority('quality:read')")
    public ApiResponse<PageResult<QualityInspectionResponse>> list(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size,
            @RequestParam(required = false) Long orderId) {
        return ApiResponse.ok(qualityService.list(page, size, orderId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('quality:create')")
    public ApiResponse<QualityInspectionResponse> inspect(@Valid @RequestBody QualityInspectionRequest request) {
        return ApiResponse.ok(qualityService.inspect(request));
    }
}
