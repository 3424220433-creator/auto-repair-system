package com.autorepair.service;

import com.autorepair.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptServiceTest {

    @Test
    void locksUserAfterThresholdAndReleasesAfterDuration() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-09T12:00:00Z"));
        LoginAttemptService service = new LoginAttemptService(3, 15, clock);

        service.recordFailure("alice");
        service.recordFailure("alice");
        assertThatCode(() -> service.checkNotLocked("alice")).doesNotThrowAnyException();

        service.recordFailure("alice");
        assertThatThrownBy(() -> service.checkNotLocked("alice"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));

        clock.advanceMinutes(14);
        assertThatThrownBy(() -> service.checkNotLocked("alice"))
                .isInstanceOf(BusinessException.class);

        clock.advanceMinutes(1);
        assertThatCode(() -> service.checkNotLocked("alice")).doesNotThrowAnyException();
    }

    @Test
    void recordSuccessClearsPriorFailures() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-09T12:00:00Z"));
        LoginAttemptService service = new LoginAttemptService(3, 15, clock);

        service.recordFailure("bob");
        service.recordFailure("bob");
        service.recordSuccess("bob");

        service.recordFailure("bob");
        service.recordFailure("bob");
        assertThatCode(() -> service.checkNotLocked("bob")).doesNotThrowAnyException();
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        void advanceMinutes(long minutes) {
            this.current = this.current.plus(minutes, ChronoUnit.MINUTES);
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
