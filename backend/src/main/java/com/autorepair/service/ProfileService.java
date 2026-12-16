package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.dto.PasswordChangeRequest;
import com.autorepair.dto.ProfileUpdateRequest;
import com.autorepair.entity.User;
import com.autorepair.mapper.UserMapper;
import com.autorepair.security.LoginUser;
import com.autorepair.security.LoginUserService;
import com.autorepair.security.RefreshTokenService;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.ProfileResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Handles profile inspection, self-service profile updates, and password rotation.
 */
@Service
@RequiredArgsConstructor
public class ProfileService {
    private final UserMapper userMapper;
    private final LoginUserService loginUserService;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;

    public ProfileResponse currentProfile() {
        Long userId = SecurityUtils.currentUserId();
        User user = requireCurrentUser(userId);
        LoginUser loginUser = loginUserService.loadByUserId(userId);
        return ProfileResponse.from(user, loginUser);
    }

    @Transactional
    public ProfileResponse updateProfile(ProfileUpdateRequest request) {
        Long userId = SecurityUtils.currentUserId();
        User user = requireCurrentUser(userId);
        user.setRealName(request.getRealName().trim());
        user.setPhone(request.getPhone() == null ? null : request.getPhone().trim());
        userMapper.updateById(user);
        User updated = requireCurrentUser(userId);
        LoginUser loginUser = loginUserService.loadByUserId(userId);
        return ProfileResponse.from(updated, loginUser);
    }

    @Transactional
    public void changePassword(PasswordChangeRequest request) {
        Long userId = SecurityUtils.currentUserId();
        User user = requireCurrentUser(userId);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("原密码不正确");
        }
        authService.validatePassword(request.getNewPassword());
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw BusinessException.badRequest("新密码不能与原密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(user);
        refreshTokenService.revokeByUserId(userId);
        if (userMapper.incrementTokenVersion(userId, LocalDateTime.now()) == 0) {
            throw BusinessException.unauthorized("登录凭证已失效");
        }
    }

    private User requireCurrentUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.unauthorized("用户不存在或已注销");
        }
        return user;
    }
}
