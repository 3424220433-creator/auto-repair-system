package com.autorepair.service;

import com.autorepair.common.BusinessException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Fixed-window in-memory rate limiter for protecting sensitive API endpoints.
 */
@Service
public class RateLimitService {
    private final Clock clock;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    @Autowired
    public RateLimitService() {
        this(Clock.systemUTC());
    }

    RateLimitService(Clock clock) {
        this.clock = clock;
    }

    public void checkAllowed(String key, int maxRequests, int windowSeconds) {
        if (maxRequests <= 0 || windowSeconds <= 0) {
            return;
        }
        Instant now = clock.instant();
        AtomicBoolean exceeded = new AtomicBoolean(false);
        counters.compute(key, (k, existing) -> {
            if (existing == null || !now.isBefore(existing.windowEnd())) {
                return new WindowCounter(1, now.plusSeconds(windowSeconds));
            }
            if (existing.count() >= maxRequests) {
                exceeded.set(true);
                return existing;
            }
            return new WindowCounter(existing.count() + 1, existing.windowEnd());
        });
        if (exceeded.get()) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后再试");
        }
    }

    public void clearAll() {
        counters.clear();
    }

    private record WindowCounter(int count, Instant windowEnd) {
    }
}
