package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.vo.CaptchaResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CaptchaServiceTest {
    private static final Pattern SVG_TEXT_PATTERN = Pattern.compile("<text[^>]*>([A-Za-z0-9])</text>");

    @Test
    void generatesSvgAndVerifiesCaseInsensitivelyWithSingleUseAndTtl() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-11T08:00:00Z"));
        CaptchaService service = new CaptchaService(null, false, 60, clock);

        CaptchaResponse first = service.generate();
        assertThat(first.getCaptchaId()).isNotBlank();
        assertThat(first.getImageBase64()).startsWith("data:image/svg+xml;base64,");
        assertThat(first.getExpiresInSeconds()).isEqualTo(60);

        String code = decodeCode(first.getImageBase64());
        assertThatCode(() -> service.verify(first.getCaptchaId(), code.toLowerCase())).doesNotThrowAnyException();

        assertThatThrownBy(() -> service.verify(first.getCaptchaId(), code))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        CaptchaResponse second = service.generate();
        String secondCode = decodeCode(second.getImageBase64());
        clock.advanceSeconds(61);
        assertThatThrownBy(() -> service.verify(second.getCaptchaId(), secondCode))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        CaptchaResponse third = service.generate();
        assertThatThrownBy(() -> service.verify(third.getCaptchaId(), "WRONG"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> service.verify(" ", "ABCD"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    @SuppressWarnings("unchecked")
    void usesRedisWhenAvailableAndDegradesToInMemoryOnRedisFailure() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        CaptchaService service = new CaptchaService(redisTemplate, true, 120, Clock.systemUTC());
        CaptchaResponse captcha = service.generate();
        String code = decodeCode(captcha.getImageBase64());

        verify(valueOps).set("auth:captcha:" + captcha.getCaptchaId(), code, Duration.ofSeconds(120));

        when(valueOps.getAndDelete("auth:captcha:" + captcha.getCaptchaId())).thenReturn(code);
        assertThatCode(() -> service.verify(captcha.getCaptchaId(), code)).doesNotThrowAnyException();

        // Force exception when writing to Redis and confirm fallback still completes generate + verify
        StringRedisTemplate brokenRedis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> brokenOps = mock(ValueOperations.class);
        when(brokenRedis.opsForValue()).thenReturn(brokenOps);
        org.mockito.Mockito.doThrow(new RedisConnectionFailureException("connection refused"))
                .when(brokenOps).set(anyString(), anyString(), any(Duration.class));

        CaptchaService degradedService = new CaptchaService(brokenRedis, true, 120, Clock.systemUTC());
        CaptchaResponse fallbackCaptcha = degradedService.generate();
        String fallbackCode = decodeCode(fallbackCaptcha.getImageBase64());
        assertThatCode(() -> degradedService.verify(fallbackCaptcha.getCaptchaId(), fallbackCode))
                .doesNotThrowAnyException();
    }

    private String decodeCode(String imageBase64) {
        String base64 = imageBase64.substring("data:image/svg+xml;base64,".length());
        String svg = new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
        Matcher matcher = SVG_TEXT_PATTERN.matcher(svg);
        StringBuilder code = new StringBuilder();
        while (matcher.find()) {
            code.append(matcher.group(1));
        }
        assertThat(code).hasSize(4);
        return code.toString();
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
