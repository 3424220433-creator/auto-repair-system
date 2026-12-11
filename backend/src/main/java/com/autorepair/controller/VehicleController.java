package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.PageResult;
import com.autorepair.dto.VehicleRequest;
import com.autorepair.service.VehicleService;
import com.autorepair.vo.VehicleHistoryResponse;
import com.autorepair.vo.VehicleResponse;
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
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleController {
    private final VehicleService vehicleService;

    @GetMapping
    @PreAuthorize("hasAuthority('vehicle:read')")
    public ApiResponse<PageResult<VehicleResponse>> list(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size,
            @RequestParam(required = false) String plateNumber) {
        return ApiResponse.ok(vehicleService.list(page, size, plateNumber));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('vehicle:read')")
    public ApiResponse<VehicleResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(vehicleService.get(id));
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAuthority('vehicle:read')")
    public ApiResponse<VehicleHistoryResponse> history(@PathVariable Long id) {
        return ApiResponse.ok(vehicleService.history(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('vehicle:create')")
    public ApiResponse<VehicleResponse> create(@Valid @RequestBody VehicleRequest request) {
        return ApiResponse.ok(vehicleService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('vehicle:update')")
    public ApiResponse<VehicleResponse> update(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        return ApiResponse.ok(vehicleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('vehicle:delete')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        vehicleService.delete(id);
        return ApiResponse.ok();
    }
}
