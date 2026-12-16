package com.autorepair.service;

import com.autorepair.vo.DashboardSummaryResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;

/**
 * 运营看板缓存。Redis 不可用时自动降级为直接查询数据库，不影响接口可用性。
 */
@Slf4j
@Component
public class DashboardCacheService {
    private static final String CACHE_KEY = "dashboard:summary";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final boolean redisEnabled;
    private final Duration ttl;
    private volatile boolean redisAvailable;

    public DashboardCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper,
                                 @Value("${app.redis.enabled:true}") boolean redisEnabled,
                                 @Value("${app.dashboard.cache-ttl-seconds:30}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.redisEnabled = redisEnabled;
        this.redisAvailable = redisEnabled;
        this.ttl = Duration.ofSeconds(ttlSeconds);
    }

    public DashboardSummaryResponse get() {
        if (!usable()) {
            return null;
        }
        try {
            String json = redisTemplate.opsForValue().get(CACHE_KEY);
            return json == null ? null : objectMapper.readValue(json, DashboardSummaryResponse.class);
        } catch (Exception ex) {
            degrade(ex);
            return null;
        }
    }

    public void put(DashboardSummaryResponse summary) {
        if (!usable()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(CACHE_KEY, objectMapper.writeValueAsString(summary), ttl);
        } catch (Exception ex) {
            degrade(ex);
        }
    }

    public void evict() {
        if (!usable()) {
            return;
        }
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteCache();
                }
            });
            return;
        }
        deleteCache();
    }

    private void deleteCache() {
        if (!usable()) {
            return;
        }
        try {
            redisTemplate.delete(CACHE_KEY);
        } catch (Exception ex) {
            degrade(ex);
        }
    }

    private boolean usable() {
        return redisEnabled && redisAvailable;
    }

    private void degrade(Exception ex) {
        if (redisAvailable) {
            redisAvailable = false;
            log.warn("Redis 不可用，运营看板缓存降级为直接查询数据库：{}", ex.getMessage());
        }
    }
}
