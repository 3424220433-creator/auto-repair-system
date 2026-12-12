package com.autorepair.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 基于 Redis SET NX 的分布式锁。Redis 未启用或不可用时降级为进程内锁，
 * 保证单体部署与自动化测试环境仍可串行化发料、收款等关键操作。
 */
@Slf4j
@Component
public class RedisLockService {
    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> releaseLockScript;
    private final boolean redisEnabled;
    private final Map<String, LocalLock> localLocks = new ConcurrentHashMap<>();
    private volatile boolean redisAvailable;

    public RedisLockService(StringRedisTemplate redisTemplate,
                            DefaultRedisScript<Long> releaseLockScript,
                            @Value("${app.redis.enabled:true}") boolean redisEnabled) {
        this.redisTemplate = redisTemplate;
        this.releaseLockScript = releaseLockScript;
        this.redisEnabled = redisEnabled;
        this.redisAvailable = redisEnabled;
    }

    public LockHandle tryLock(String key, Duration ttl) {
        String token = UUID.randomUUID().toString();
        if (redisEnabled && redisAvailable) {
            try {
                Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, token, ttl);
                return Boolean.TRUE.equals(acquired) ? new LockHandle(this, key, token, true) : null;
            } catch (RuntimeException ex) {
                degrade(ex);
            }
        }
        return tryLocalLock(key, token, ttl);
    }

    private LockHandle tryLocalLock(String key, String token, Duration ttl) {
        long expireAt = System.currentTimeMillis() + ttl.toMillis();
        LocalLock candidate = new LocalLock(token, expireAt);
        LocalLock existing = localLocks.putIfAbsent(key, candidate);
        if (existing == null) {
            return new LockHandle(this, key, token, false);
        }
        if (existing.expireAt() > System.currentTimeMillis()) {
            return null;
        }
        return localLocks.replace(key, existing, candidate)
                ? new LockHandle(this, key, token, false) : null;
    }

    void release(LockHandle handle) {
        if (handle.redisBacked) {
            try {
                redisTemplate.execute(releaseLockScript, List.of(handle.key), handle.token);
            } catch (RuntimeException ex) {
                degrade(ex);
            }
            return;
        }
        localLocks.computeIfPresent(handle.key,
                (key, lock) -> lock.token().equals(handle.token) ? null : lock);
    }

    private void degrade(RuntimeException ex) {
        if (redisAvailable) {
            redisAvailable = false;
            log.warn("Redis 不可用，分布式锁降级为进程内锁：{}", ex.getMessage());
        }
    }

    private record LocalLock(String token, long expireAt) {
    }

    public static final class LockHandle implements AutoCloseable {
        private final RedisLockService owner;
        private final String key;
        private final String token;
        private final boolean redisBacked;

        private LockHandle(RedisLockService owner, String key, String token, boolean redisBacked) {
            this.owner = owner;
            this.key = key;
            this.token = token;
            this.redisBacked = redisBacked;
        }

        @Override
        public void close() {
            owner.release(this);
        }
    }
}
