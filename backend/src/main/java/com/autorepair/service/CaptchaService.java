package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.vo.CaptchaResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Generates SVG captchas backed by Redis with automatic in-memory fallback when Redis is disabled or unavailable.
 */
@Slf4j
@Service
public class CaptchaService {
    private static final String KEY_PREFIX = "auth:captcha:";
    private static final String CHARSET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String[] CHAR_COLORS = {"#1f3a5f", "#0f766e", "#7c2d12", "#4338ca"};
    private static final int CODE_LENGTH = 4;

    private final StringRedisTemplate redisTemplate;
    private final boolean redisEnabled;
    private final Duration ttl;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final ConcurrentHashMap<String, StoredCaptcha> fallbackStore = new ConcurrentHashMap<>();
    private volatile boolean redisAvailable;

    @Autowired
    public CaptchaService(StringRedisTemplate redisTemplate,
                          @Value("${app.redis.enabled:true}") boolean redisEnabled,
                          @Value("${app.security.captcha-ttl-seconds:180}") long ttlSeconds) {
        this(redisTemplate, redisEnabled, ttlSeconds, Clock.systemUTC());
    }

    CaptchaService(StringRedisTemplate redisTemplate, boolean redisEnabled, long ttlSeconds, Clock clock) {
        this.redisTemplate = redisTemplate;
        this.redisEnabled = redisEnabled;
        this.redisAvailable = redisEnabled && redisTemplate != null;
        this.ttl = Duration.ofSeconds(Math.max(10L, ttlSeconds));
        this.clock = clock;
    }

    public CaptchaResponse generate() {
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        String code = randomCode();
        saveCode(captchaId, code);
        String svg = renderSvg(code);
        String imageBase64 = "data:image/svg+xml;base64,"
                + Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        return new CaptchaResponse(captchaId, imageBase64, ttl.getSeconds());
    }

    public void verify(String captchaId, String captchaCode) {
        if (captchaId == null || captchaId.isBlank() || captchaCode == null || captchaCode.isBlank()) {
            throw BusinessException.badRequest("请输入图形验证码");
        }
        String stored = consumeCode(captchaId.trim());
        if (stored == null) {
            throw BusinessException.badRequest("图形验证码已过期，请刷新后重试");
        }
        if (!stored.equalsIgnoreCase(captchaCode.trim())) {
            throw BusinessException.badRequest("图形验证码错误");
        }
    }

    private void saveCode(String captchaId, String code) {
        if (usable()) {
            try {
                redisTemplate.opsForValue().set(KEY_PREFIX + captchaId, code, ttl);
                return;
            } catch (Exception ex) {
                degrade(ex);
            }
        }
        Instant now = clock.instant();
        pruneExpired(now);
        fallbackStore.put(captchaId, new StoredCaptcha(code, now.plus(ttl)));
    }

    private String consumeCode(String captchaId) {
        if (usable()) {
            try {
                return redisTemplate.opsForValue().getAndDelete(KEY_PREFIX + captchaId);
            } catch (Exception ex) {
                degrade(ex);
            }
        }
        Instant now = clock.instant();
        StoredCaptcha entry = fallbackStore.remove(captchaId);
        if (entry == null || entry.expiresAt().isBefore(now)) {
            return null;
        }
        return entry.code();
    }

    private void pruneExpired(Instant now) {
        for (Map.Entry<String, StoredCaptcha> entry : fallbackStore.entrySet()) {
            if (entry.getValue().expiresAt().isBefore(now)) {
                fallbackStore.remove(entry.getKey(), entry.getValue());
            }
        }
    }

    private String randomCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CHARSET.charAt(random.nextInt(CHARSET.length())));
        }
        return sb.toString();
    }

    private String renderSvg(String code) {
        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"120\" height=\"40\" viewBox=\"0 0 120 40\">");
        svg.append("<rect width=\"120\" height=\"40\" rx=\"6\" fill=\"#f4f6f9\"/>");
        for (int i = 0; i < 4; i++) {
            int x1 = random.nextInt(120);
            int y1 = random.nextInt(40);
            int x2 = random.nextInt(120);
            int y2 = random.nextInt(40);
            svg.append("<line x1=\"").append(x1).append("\" y1=\"").append(y1)
                    .append("\" x2=\"").append(x2).append("\" y2=\"").append(y2)
                    .append("\" stroke=\"#cbd5e1\" stroke-width=\"1.2\"/>");
        }
        for (int i = 0; i < code.length(); i++) {
            int x = 16 + i * 24;
            int y = 26 + random.nextInt(5) - 2;
            int rotate = random.nextInt(25) - 12;
            String color = CHAR_COLORS[random.nextInt(CHAR_COLORS.length)];
            svg.append("<text x=\"").append(x).append("\" y=\"").append(y)
                    .append("\" font-family=\"monospace, sans-serif\" font-size=\"22\" font-weight=\"700\" fill=\"")
                    .append(color).append("\" transform=\"rotate(").append(rotate).append(" ").append(x).append(" ")
                    .append(y).append(")\">").append(code.charAt(i)).append("</text>");
        }
        svg.append("</svg>");
        return svg.toString();
    }

    private boolean usable() {
        return redisEnabled && redisAvailable && redisTemplate != null;
    }

    private void degrade(Exception ex) {
        if (redisAvailable) {
            redisAvailable = false;
            log.warn("Redis unavailable for captcha store, falling back to in-memory store: {}", ex.getMessage());
        }
    }

    private record StoredCaptcha(String code, Instant expiresAt) {
    }
}
