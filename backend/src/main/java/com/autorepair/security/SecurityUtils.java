package com.autorepair.security;

import com.autorepair.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static LoginUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser)) {
            throw BusinessException.unauthorized("请先登录");
        }
        return (LoginUser) authentication.getPrincipal();
    }

    public static Long currentUserId() {
        return currentUser().getUserId();
    }
}
