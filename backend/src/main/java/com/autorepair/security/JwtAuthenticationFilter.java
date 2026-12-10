package com.autorepair.security;

import com.autorepair.common.BusinessException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final LoginUserService loginUserService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final LoginUser loginUser;
        try {
            String token = authorization.substring(7);
            Jws<Claims> claims = jwtService.parseToken(token);
            String tokenType = claims.getBody().get("tokenType", String.class);
            if (JwtService.TOKEN_TYPE_REFRESH.equals(tokenType)) {
                SecurityResponseWriter.write(response, 401, "请使用访问凭证调用接口");
                return;
            }
            Long userId = Long.valueOf(claims.getBody().getSubject());
            Integer tokenVersion = claims.getBody().get("tokenVersion", Integer.class);
            loginUser = loginUserService.loadByUserId(userId);
            if (!loginUser.isEnabled() || tokenVersion == null
                    || !tokenVersion.equals(loginUser.getTokenVersion())) {
                SecurityResponseWriter.write(response, 401, "登录凭证已失效，请重新登录");
                return;
            }
        } catch (JwtException | IllegalArgumentException | BusinessException ex) {
            SecurityContextHolder.clearContext();
            SecurityResponseWriter.write(response, 401, "登录凭证无效或已过期");
            return;
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }
}
