package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.AuditLog;
import com.autorepair.common.RateLimit;
import com.autorepair.dto.PasswordChangeRequest;
import com.autorepair.dto.ProfileUpdateRequest;
import com.autorepair.service.ProfileService;
import com.autorepair.vo.ProfileResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Self-service endpoints for the currently authenticated user.
 */
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {
    private final ProfileService profileService;

    @GetMapping
    public ApiResponse<ProfileResponse> getProfile() {
        return ApiResponse.ok(profileService.currentProfile());
    }

    @PutMapping
    @AuditLog(module = "个人中心", action = "更新个人资料")
    public ApiResponse<ProfileResponse> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        return ApiResponse.ok(profileService.updateProfile(request));
    }

    @PutMapping("/password")
    @AuditLog(module = "个人中心", action = "修改登录密码")
    @RateLimit(windowSeconds = 60, maxRequests = 10, keyPrefix = "profile:password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        profileService.changePassword(request);
        return ApiResponse.ok();
    }
}
