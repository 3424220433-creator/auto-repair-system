package com.autorepair.aspect;

import com.autorepair.common.RateLimit;
import com.autorepair.security.LoginUser;
import com.autorepair.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * AOP aspect that intercepts {@link RateLimit} methods and checks request quotas.
 */
@Aspect
@Order(2)
@Component
@RequiredArgsConstructor
public class RateLimitAspect {
    private final RateLimitService rateLimitService;

    @Before("@annotation(rateLimit)")
    public void enforceRateLimit(JoinPoint joinPoint, RateLimit rateLimit) {
        String prefix = StringUtils.hasText(rateLimit.keyPrefix())
                ? rateLimit.keyPrefix()
                : joinPoint.getSignature().toShortString();
        String key = prefix + ":" + resolveClientIdentity();
        rateLimitService.checkAllowed(key, rateLimit.maxRequests(), rateLimit.windowSeconds());
    }

    private String resolveClientIdentity() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser) {
            return "u:" + loginUser.getUserId();
        }
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (StringUtils.hasText(forwarded)) {
                return "ip:" + forwarded.split(",")[0].trim();
            }
            if (StringUtils.hasText(request.getRemoteAddr())) {
                return "ip:" + request.getRemoteAddr();
            }
        }
        return "ip:unknown";
    }
}
