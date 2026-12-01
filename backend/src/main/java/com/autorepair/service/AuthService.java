package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.dto.LoginRequest;
import com.autorepair.dto.RegisterRequest;
import com.autorepair.entity.Role;
import com.autorepair.entity.User;
import com.autorepair.entity.UserRole;
import com.autorepair.mapper.PermissionMapper;
import com.autorepair.mapper.RoleMapper;
import com.autorepair.mapper.UserMapper;
import com.autorepair.mapper.UserRoleMapper;
import com.autorepair.security.JwtService;
import com.autorepair.security.LoginUser;
import com.autorepair.security.LoginUserService;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.AuthResponse;
import com.autorepair.vo.CurrentUserResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{6,64}$");
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginUserService loginUserService;

    @Transactional
    public CurrentUserResponse register(RegisterRequest request) {
        validatePassword(request.getPassword());
        if (userMapper.findByUsername(request.getUsername()) != null) {
            throw BusinessException.conflict("用户名已存在");
        }
        Role ownerRole = roleMapper.selectOne(new QueryWrapper<Role>().eq("code", "OWNER"));
        if (ownerRole == null) {
            throw new IllegalStateException("OWNER role is not initialized");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setEnabled(true);
        user.setTokenVersion(0);
        user.setDeleted(0);
        userMapper.insert(user);
        userRoleMapper.insert(new UserRole(user.getId(), ownerRole.getId()));
        return CurrentUserResponse.from(toLoginUser(user));
    }

    public AuthResponse login(LoginRequest request) {
        User user = userMapper.findByUsername(request.getUsername());
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())
                || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        LoginUser loginUser = toLoginUser(user);
        String token = jwtService.generateToken(loginUser);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationSeconds(),
                CurrentUserResponse.from(loginUser));
    }

    @Transactional
    public void logout() {
        Long userId = SecurityUtils.currentUserId();
        if (userMapper.incrementTokenVersion(userId) == 0) {
            throw BusinessException.unauthorized("登录凭证已失效");
        }
    }

    public CurrentUserResponse currentUser() {
        return CurrentUserResponse.from(loginUserService.loadByUserId(SecurityUtils.currentUserId()));
    }

    public void validatePassword(String password) {
        if (password == null || !PASSWORD_PATTERN.matcher(password).matches()) {
            throw BusinessException.badRequest("密码须为6-64位且同时包含字母和数字");
        }
    }

    private LoginUser toLoginUser(User user) {
        return new LoginUser(user, roleMapper.findByUserId(user.getId()), permissionMapper.findByUserId(user.getId()));
    }
}
