package com.autorepair.controller;

import com.autorepair.common.ApiResponse;
import com.autorepair.service.RoleService;
import com.autorepair.vo.PermissionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/permissions")
@RequiredArgsConstructor
public class PermissionController {
    private final RoleService roleService;

    @GetMapping
    @PreAuthorize("hasAuthority('role:read')")
    public ApiResponse<List<PermissionResponse>> list() {
        return ApiResponse.ok(roleService.listPermissions());
    }
}
