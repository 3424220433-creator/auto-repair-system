package com.autorepair.service;

import com.autorepair.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimitServiceTest {

    @Test
    void enforcesQuotaWithinWindowAndResetsAfterWindowExpires() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-09T12:00:00Z"));
        RateLimitService service = new RateLimitService(clock);

        assertThatCode(() -> service.checkAllowed("auth:login:ip:1.2.3.4", 2, 60)).doesNotThrowAnyException();
        assertThatCode(() -> service.checkAllowed("auth:login:ip:1.2.3.4", 2, 60)).doesNotThrowAnyException();

        assertThatThrownBy(() -> service.checkAllowed("auth:login:ip:1.2.3.4", 2, 60))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));

        // Different key stays unaffected
        assertThatCode(() -> service.checkAllowed("auth:login:ip:5.6.7.8", 2, 60)).doesNotThrowAnyException();

        clock.advanceSeconds(60);
        assertThatCode(() -> service.checkAllowed("auth:login:ip:1.2.3.4", 2, 60)).doesNotThrowAnyException();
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
