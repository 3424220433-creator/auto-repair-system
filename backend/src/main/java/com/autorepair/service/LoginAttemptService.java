package com.autorepair.service;

import com.autorepair.common.BusinessException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks consecutive failed login attempts per username and temporarily locks
 * logins after reaching the configured failure threshold.
 */
@Service
public class LoginAttemptService {
    private final int maxAttempts;
    private final long lockMinutes;
    private final Clock clock;
    private final Map<String, AttemptState> attempts = new ConcurrentHashMap<>();

    @Autowired
    public LoginAttemptService(
            @Value("${app.security.max-login-attempts:5}") int maxAttempts,
            @Value("${app.security.lock-minutes:15}") long lockMinutes) {
        this(maxAttempts, lockMinutes, Clock.systemUTC());
    }

    LoginAttemptService(int maxAttempts, long lockMinutes, Clock clock) {
        this.maxAttempts = maxAttempts;
        this.lockMinutes = lockMinutes;
        this.clock = clock;
    }

    public void checkNotLocked(String username) {
        if (username == null) {
            return;
        }
        String key = normalize(username);
        AttemptState state = attempts.get(key);
        if (state == null || state.lockedUntil == null) {
            return;
        }
        Instant now = clock.instant();
        if (now.isBefore(state.lockedUntil)) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "登录失败次数过多，请稍后再试");
        }
        attempts.remove(key, state);
    }

    public void recordFailure(String username) {
        if (username == null) {
            return;
        }
        String key = normalize(username);
        Instant now = clock.instant();
        attempts.compute(key, (k, existing) -> {
            if (existing == null || (existing.lockedUntil != null && !now.isBefore(existing.lockedUntil))) {
                int count = 1;
                Instant lockUntil = count >= maxAttempts ? now.plus(lockMinutes, ChronoUnit.MINUTES) : null;
                return new AttemptState(count, lockUntil);
            }
            int nextCount = existing.failures + 1;
            Instant lockUntil = nextCount >= maxAttempts
                    ? (existing.lockedUntil != null ? existing.lockedUntil : now.plus(lockMinutes, ChronoUnit.MINUTES))
                    : null;
            return new AttemptState(nextCount, lockUntil);
        });
    }

    public void recordSuccess(String username) {
        if (username != null) {
            attempts.remove(normalize(username));
        }
    }

    public void clearAll() {
        attempts.clear();
    }

    private String normalize(String username) {
        return username.trim();
    }

    private record AttemptState(int failures, Instant lockedUntil) {
    }
}
