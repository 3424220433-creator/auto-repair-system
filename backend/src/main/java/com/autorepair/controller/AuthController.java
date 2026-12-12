package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.RateLimit;
import com.autorepair.dto.LoginRequest;
import com.autorepair.dto.RefreshTokenRequest;
import com.autorepair.dto.RegisterRequest;
import com.autorepair.service.AuthService;
import com.autorepair.vo.AuthResponse;
import com.autorepair.vo.CurrentUserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    @RateLimit(windowSeconds = 60, maxRequests = 60, keyPrefix = "auth:register")
    public ApiResponse<CurrentUserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    @RateLimit(windowSeconds = 60, maxRequests = 60, keyPrefix = "auth:login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @RateLimit(windowSeconds = 60, maxRequests = 60, keyPrefix = "auth:refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        authService.logout();
        return ApiResponse.ok();
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me() {
        return ApiResponse.ok(authService.currentUser());
    }
}
