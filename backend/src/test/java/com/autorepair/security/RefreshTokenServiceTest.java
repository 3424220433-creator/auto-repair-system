package com.autorepair.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenServiceTest {

    @Test
    void consumeIsSingleUseAndChecksUserAndExpiration() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-09T12:00:00Z"));
        RefreshTokenService service = new RefreshTokenService(clock);

        service.register("jti-1", 10L, clock.instant().plusSeconds(300));
        assertThat(service.consume("jti-1", 99L)).isFalse();
        assertThat(service.consume("jti-1", 10L)).isFalse();

        service.register("jti-2", 10L, clock.instant().plusSeconds(300));
        assertThat(service.consume("jti-2", 10L)).isTrue();
        assertThat(service.consume("jti-2", 10L)).isFalse();

        service.register("jti-3", 10L, clock.instant().plusSeconds(60));
        clock.advanceSeconds(61);
        assertThat(service.consume("jti-3", 10L)).isFalse();
    }

    @Test
    void revokeByUserIdInvalidatesAllStoredTokensForUser() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-09T12:00:00Z"));
        RefreshTokenService service = new RefreshTokenService(clock);

        service.register("jti-a", 1L, clock.instant().plusSeconds(300));
        service.register("jti-b", 2L, clock.instant().plusSeconds(300));

        service.revokeByUserId(1L);
        assertThat(service.consume("jti-a", 1L)).isFalse();
        assertThat(service.consume("jti-b", 2L)).isTrue();
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        void advanceSeconds(long seconds) {
            this.current = this.current.plusSeconds(seconds);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}
