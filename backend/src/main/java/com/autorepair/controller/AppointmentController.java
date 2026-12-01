package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.PageResult;
import com.autorepair.dto.AppointmentRequest;
import com.autorepair.dto.ReasonRequest;
import com.autorepair.service.AppointmentService;
import com.autorepair.vo.AppointmentResponse;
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

@Validated
@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {
    private final AppointmentService appointmentService;

    @GetMapping
    @PreAuthorize("hasAuthority('appointment:read')")
    public ApiResponse<PageResult<AppointmentResponse>> list(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long size,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(appointmentService.list(page, size, status));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('appointment:create')")
    public ApiResponse<AppointmentResponse> create(@Valid @RequestBody AppointmentRequest request) {
        return ApiResponse.ok(appointmentService.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('appointment:read')")
    public ApiResponse<AppointmentResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(appointmentService.get(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('appointment:update')")
    public ApiResponse<AppointmentResponse> update(@PathVariable Long id,
                                                    @Valid @RequestBody AppointmentRequest request) {
        return ApiResponse.ok(appointmentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('appointment:delete')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        appointmentService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAuthority('appointment:accept')")
    public ApiResponse<AppointmentResponse> accept(@PathVariable Long id) {
        return ApiResponse.ok(appointmentService.accept(id));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('appointment:reject')")
    public ApiResponse<AppointmentResponse> reject(@PathVariable Long id,
                                                    @Valid @RequestBody ReasonRequest request) {
        return ApiResponse.ok(appointmentService.reject(id, request));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('appointment:update')")
    public ApiResponse<AppointmentResponse> cancel(@PathVariable Long id) {
        return ApiResponse.ok(appointmentService.cancel(id));
    }

    @PostMapping("/{id}/convert")
    @PreAuthorize("hasAuthority('appointment:convert')")
    public ApiResponse<WorkOrderResponse> convert(@PathVariable Long id) {
        return ApiResponse.ok(appointmentService.convert(id));
    }
}
