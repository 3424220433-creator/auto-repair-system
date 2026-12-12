package com.autorepair;

import com.autorepair.service.RedisLockService;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class RedisLockServiceTest {
    private final RedisLockService lockService = new RedisLockService(null, null, false);

    @Test
    void localLockRejectsConcurrentHolderAndAllowsRetryAfterRelease() {
        try (RedisLockService.LockHandle first = lockService.tryLock("lock:test", Duration.ofSeconds(5))) {
            assertThat(first).isNotNull();
            assertThat(lockService.tryLock("lock:test", Duration.ofSeconds(5))).isNull();
        }
        try (RedisLockService.LockHandle second = lockService.tryLock("lock:test", Duration.ofSeconds(5))) {
            assertThat(second).isNotNull();
        }
    }

    @Test
    void expiredLocalLockCanBeReacquired() throws Exception {
        try (RedisLockService.LockHandle first = lockService.tryLock("lock:expire", Duration.ofMillis(30))) {
            assertThat(first).isNotNull();
            Thread.sleep(60);
            try (RedisLockService.LockHandle second = lockService.tryLock("lock:expire", Duration.ofSeconds(5))) {
                assertThat(second).isNotNull();
            }
        }
    }
}
