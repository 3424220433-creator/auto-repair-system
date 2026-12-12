package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.dto.VerificationConsumeRequest;
import com.autorepair.service.VerificationCodeService;
import com.autorepair.vo.VerificationCodeResponse;
import com.autorepair.vo.VerificationResultResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class VerificationController {
    private final VerificationCodeService verificationCodeService;

    @PostMapping("/appointments/{id}/verification-code")
    @PreAuthorize("hasAuthority('verification:issue')")
    public ApiResponse<VerificationCodeResponse> issue(@PathVariable Long id) {
        return ApiResponse.ok(verificationCodeService.issueForAppointment(id));
    }

    @PostMapping("/verifications/consume")
    @PreAuthorize("hasAuthority('verification:consume')")
    public ApiResponse<VerificationResultResponse> consume(@Valid @RequestBody VerificationConsumeRequest request) {
        return ApiResponse.ok(verificationCodeService.consume(request.getCode()));
    }
}
