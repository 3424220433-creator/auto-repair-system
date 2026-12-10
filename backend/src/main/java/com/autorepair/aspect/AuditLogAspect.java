package com.autorepair.aspect;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.AuditLog;
import com.autorepair.dto.LoginRequest;
import com.autorepair.dto.RegisterRequest;
import com.autorepair.entity.SysAuditLog;
import com.autorepair.security.LoginUser;
import com.autorepair.service.AuditLogService;
import com.autorepair.vo.AuthResponse;
import com.autorepair.vo.CurrentUserResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * AOP aspect that captures controller execution metadata for {@link AuditLog}-annotated endpoints.
 */
@Slf4j
@Aspect
@Order(1)
@Component
@RequiredArgsConstructor
public class AuditLogAspect {
    private static final int MAX_ERROR_LENGTH = 300;
    private final AuditLogService auditLogService;

    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint joinPoint, AuditLog auditLog) throws Throwable {
        long startNanos = System.nanoTime();
        OperatorInfo operator = resolveOperatorBefore(joinPoint.getArgs());
        RequestInfo requestInfo = resolveRequestInfo();
        boolean success = true;
        String errorMessage = null;
        Object result = null;
        try {
            result = joinPoint.proceed();
            operator = enrichOperatorFromResult(operator, result);
            return result;
        } catch (Throwable ex) {
            success = false;
            errorMessage = truncate(ex.getMessage());
            throw ex;
        } finally {
            long durationMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
            persistQuietly(operator, requestInfo, auditLog, success, errorMessage, durationMs);
        }
    }

    private void persistQuietly(OperatorInfo operator, RequestInfo requestInfo, AuditLog auditLog,
                                boolean success, String errorMessage, long durationMs) {
        try {
            SysAuditLog entry = new SysAuditLog();
            entry.setOperatorId(operator.userId());
            entry.setOperatorUsername(operator.username());
            entry.setModule(auditLog.module());
            entry.setAction(auditLog.action());
            entry.setHttpMethod(requestInfo.method());
            entry.setRequestUri(requestInfo.uri());
            entry.setClientIp(requestInfo.clientIp());
            entry.setSuccess(success);
            entry.setErrorMessage(errorMessage);
            entry.setDurationMs(durationMs);
            auditLogService.record(entry);
        } catch (Exception ex) {
            log.warn("Failed to record audit log for {}.{}: {}", auditLog.module(), auditLog.action(), ex.getMessage());
        }
    }

    private OperatorInfo resolveOperatorBefore(Object[] args) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LoginUser loginUser) {
            return new OperatorInfo(loginUser.getUserId(), loginUser.getUsername());
        }
        if (args != null) {
            for (Object arg : args) {
                if (arg instanceof LoginRequest loginReq && StringUtils.hasText(loginReq.getUsername())) {
                    return new OperatorInfo(null, loginReq.getUsername().trim());
                }
                if (arg instanceof RegisterRequest regReq && StringUtils.hasText(regReq.getUsername())) {
                    return new OperatorInfo(null, regReq.getUsername().trim());
                }
            }
        }
        return new OperatorInfo(null, null);
    }

    private OperatorInfo enrichOperatorFromResult(OperatorInfo current, Object result) {
        if (current.userId() != null || !(result instanceof ApiResponse<?> apiResponse)) {
            return current;
        }
        Object data = apiResponse.getData();
        if (data instanceof AuthResponse authResponse && authResponse.getUser() != null) {
            CurrentUserResponse user = authResponse.getUser();
            return new OperatorInfo(user.getId(), user.getUsername());
        }
        if (data instanceof CurrentUserResponse user) {
            return new OperatorInfo(user.getId(), user.getUsername());
        }
        return current;
    }

    private RequestInfo resolveRequestInfo() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            String ip = StringUtils.hasText(forwarded)
                    ? forwarded.split(",")[0].trim()
                    : request.getRemoteAddr();
            return new RequestInfo(
                    StringUtils.hasText(request.getMethod()) ? request.getMethod() : "UNKNOWN",
                    StringUtils.hasText(request.getRequestURI()) ? request.getRequestURI() : "UNKNOWN",
                    ip
            );
        }
        return new RequestInfo("INTERNAL", "INTERNAL", null);
    }

    private String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() <= MAX_ERROR_LENGTH ? message : message.substring(0, MAX_ERROR_LENGTH);
    }

    private record OperatorInfo(Long userId, String username) {
    }

    private record RequestInfo(String method, String uri, String clientIp) {
    }
}
