package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.dto.LoginRequest;
import com.autorepair.dto.RefreshTokenRequest;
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
import com.autorepair.security.RefreshTokenService;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.AuthResponse;
import com.autorepair.vo.CaptchaResponse;
import com.autorepair.vo.CurrentUserResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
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
    private final LoginAttemptService loginAttemptService;
    private final RefreshTokenService refreshTokenService;
    private final CaptchaService captchaService;
    @Value("${app.security.captcha-required:true}")
    private boolean captchaRequired = true;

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

    public CaptchaResponse captcha() {
        return captchaService.generate();
    }

    public AuthResponse login(LoginRequest request) {
        loginAttemptService.checkNotLocked(request.getUsername());
        if (captchaRequired || StringUtils.hasText(request.getCaptchaId()) || StringUtils.hasText(request.getCaptchaCode())) {
            captchaService.verify(request.getCaptchaId(), request.getCaptchaCode());
        }
        User user = userMapper.findByUsername(request.getUsername());
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())
                || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            loginAttemptService.recordFailure(request.getUsername());
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        loginAttemptService.recordSuccess(request.getUsername());
        LoginUser loginUser = toLoginUser(user);
        return issueTokens(loginUser);
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        final Claims claims;
        try {
            claims = jwtService.parseToken(request.getRefreshToken()).getBody();
        } catch (JwtException | IllegalArgumentException ex) {
            throw BusinessException.unauthorized("刷新凭证无效或已过期");
        }
        String tokenType = claims.get("tokenType", String.class);
        if (!JwtService.TOKEN_TYPE_REFRESH.equals(tokenType)) {
            throw BusinessException.unauthorized("刷新凭证类型无效");
        }
        Long userId;
        try {
            userId = Long.valueOf(claims.getSubject());
        } catch (NumberFormatException ex) {
            throw BusinessException.unauthorized("刷新凭证无效或已过期");
        }
        Integer tokenVersion = claims.get("tokenVersion", Integer.class);
        String jti = claims.getId();
        LoginUser loginUser = loginUserService.loadByUserId(userId);
        if (!loginUser.isEnabled() || tokenVersion == null
                || !tokenVersion.equals(loginUser.getTokenVersion())) {
            refreshTokenService.revokeByUserId(userId);
            throw BusinessException.unauthorized("登录凭证已失效，请重新登录");
        }
        if (!refreshTokenService.consume(jti, userId)) {
            // Replay or revoked refresh token detected: revoke active sessions for safety.
            userMapper.incrementTokenVersion(userId, LocalDateTime.now());
            refreshTokenService.revokeByUserId(userId);
            throw BusinessException.unauthorized("刷新凭证已失效，请重新登录");
        }
        return issueTokens(loginUser);
    }

    @Transactional
    public void logout() {
        Long userId = SecurityUtils.currentUserId();
        refreshTokenService.revokeByUserId(userId);
        if (userMapper.incrementTokenVersion(userId, LocalDateTime.now()) == 0) {
            throw BusinessException.unauthorized("登录凭证已失效");
        }
    }

    private AuthResponse issueTokens(LoginUser loginUser) {
        String accessToken = jwtService.generateToken(loginUser);
        String jti = UUID.randomUUID().toString();
        String refreshToken = jwtService.generateRefreshToken(loginUser, jti);
        Instant refreshExpiresAt = Instant.now().plusSeconds(jwtService.getRefreshExpirationSeconds());
        refreshTokenService.register(jti, loginUser.getUserId(), refreshExpiresAt);
        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getExpirationSeconds(),
                jwtService.getRefreshExpirationSeconds(),
                CurrentUserResponse.from(loginUser)
        );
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
