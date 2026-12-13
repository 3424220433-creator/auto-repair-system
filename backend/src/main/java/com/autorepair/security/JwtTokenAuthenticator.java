package com.autorepair.security;

import com.autorepair.common.BusinessException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Validates access JWTs (signature, tokenType, user enabled state, and tokenVersion).
 */
@Component
@RequiredArgsConstructor
public class JwtTokenAuthenticator {
    private final JwtService jwtService;
    private final LoginUserService loginUserService;

    public LoginUser authenticateAccessToken(String token) {
        if (token == null || token.isBlank()) {
            throw BusinessException.unauthorized("请先登录");
        }
        Jws<Claims> claims = jwtService.parseToken(token.trim());
        String tokenType = claims.getBody().get("tokenType", String.class);
        if (JwtService.TOKEN_TYPE_REFRESH.equals(tokenType)) {
            throw BusinessException.unauthorized("请使用访问凭证调用接口");
        }
        Long userId = Long.valueOf(claims.getBody().getSubject());
        Integer tokenVersion = claims.getBody().get("tokenVersion", Integer.class);
        LoginUser loginUser = loginUserService.loadByUserId(userId);
        if (!loginUser.isEnabled() || tokenVersion == null
                || !tokenVersion.equals(loginUser.getTokenVersion())) {
            throw BusinessException.unauthorized("登录凭证已失效，请重新登录");
        }
        return loginUser;
    }
}
