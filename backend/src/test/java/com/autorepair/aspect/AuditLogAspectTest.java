package com.autorepair.aspect;

import com.autorepair.common.ApiResponse;
import com.autorepair.common.AuditLog;
import com.autorepair.common.BusinessException;
import com.autorepair.dto.LoginRequest;
import com.autorepair.entity.SysAuditLog;
import com.autorepair.service.AuditLogService;
import com.autorepair.vo.AuthResponse;
import com.autorepair.vo.CurrentUserResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.annotation.Annotation;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogAspectTest {

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordsSuccessfulAuditEntryWithEnrichedUser() throws Throwable {
        AuditLogAspect aspect = new AuditLogAspect(auditLogService);
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("alice");
        loginRequest.setPassword("Secret123");

        CurrentUserResponse user = new CurrentUserResponse(7L, "alice", "Alice", Set.of("OWNER"), Set.of());
        ApiResponse<AuthResponse> apiResponse = ApiResponse.ok(
                new AuthResponse("access", "refresh", "Bearer", 7200L, 604800L, user));

        when(joinPoint.getArgs()).thenReturn(new Object[]{loginRequest});
        when(joinPoint.proceed()).thenReturn(apiResponse);

        Object returned = aspect.around(joinPoint, auditLog("认证", "用户登录"));

        assertThat(returned).isSameAs(apiResponse);
        ArgumentCaptor<SysAuditLog> captor = ArgumentCaptor.forClass(SysAuditLog.class);
        verify(auditLogService).record(captor.capture());
        SysAuditLog saved = captor.getValue();
        assertThat(saved.getModule()).isEqualTo("认证");
        assertThat(saved.getAction()).isEqualTo("用户登录");
        assertThat(saved.getOperatorId()).isEqualTo(7L);
        assertThat(saved.getOperatorUsername()).isEqualTo("alice");
        assertThat(saved.getSuccess()).isTrue();
        assertThat(saved.getErrorMessage()).isNull();
    }

    @Test
    void recordsFailedAttemptAndRethrowsBusinessException() throws Throwable {
        AuditLogAspect aspect = new AuditLogAspect(auditLogService);
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("bob");
        loginRequest.setPassword("Wrong123");

        when(joinPoint.getArgs()).thenReturn(new Object[]{loginRequest});
        when(joinPoint.proceed()).thenThrow(BusinessException.unauthorized("用户名或密码错误"));

        assertThatThrownBy(() -> aspect.around(joinPoint, auditLog("认证", "用户登录")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户名或密码错误");

        ArgumentCaptor<SysAuditLog> captor = ArgumentCaptor.forClass(SysAuditLog.class);
        verify(auditLogService).record(captor.capture());
        SysAuditLog saved = captor.getValue();
        assertThat(saved.getOperatorUsername()).isEqualTo("bob");
        assertThat(saved.getSuccess()).isFalse();
        assertThat(saved.getErrorMessage()).isEqualTo("用户名或密码错误");
    }

    @Test
    void doesNotBreakPrimaryFlowWhenAuditPersistenceFails() throws Throwable {
        AuditLogAspect aspect = new AuditLogAspect(auditLogService);
        when(joinPoint.getArgs()).thenReturn(new Object[0]);
        when(joinPoint.proceed()).thenReturn(ApiResponse.ok("ok"));
        doThrow(new RuntimeException("db busy")).when(auditLogService).record(any(SysAuditLog.class));

        Object result = aspect.around(joinPoint, auditLog("测试", "动作"));
        assertThat(result).isNotNull();
    }

    private AuditLog auditLog(String module, String action) {
        return new AuditLog() {
            @Override
            public Class<? extends Annotation> annotationType() {
                return AuditLog.class;
            }

            @Override
            public String module() {
                return module;
            }

            @Override
            public String action() {
                return action;
            }
        };
    }
}
