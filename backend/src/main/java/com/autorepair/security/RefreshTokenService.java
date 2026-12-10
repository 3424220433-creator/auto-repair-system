package com.autorepair.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks active refresh token IDs (jti) so each refresh token is single-use
 * during rotation and replay attempts can be detected.
 */
@Service
public class RefreshTokenService {
    private final Clock clock;
    private final Map<String, TokenEntry> activeTokens = new ConcurrentHashMap<>();

    @Autowired
    public RefreshTokenService() {
        this(Clock.systemUTC());
    }

    RefreshTokenService(Clock clock) {
        this.clock = clock;
    }

    public void register(String jti, Long userId, Instant expiresAt) {
        if (jti == null || userId == null || expiresAt == null) {
            return;
        }
        pruneExpired();
        activeTokens.put(jti, new TokenEntry(userId, expiresAt));
    }

    public boolean consume(String jti, Long userId) {
        if (jti == null || userId == null) {
            return false;
        }
        TokenEntry entry = activeTokens.remove(jti);
        if (entry == null) {
            return false;
        }
        return userId.equals(entry.userId()) && clock.instant().isBefore(entry.expiresAt());
    }

    public void revokeByUserId(Long userId) {
        if (userId == null) {
            return;
        }
        activeTokens.entrySet().removeIf(item -> userId.equals(item.getValue().userId()));
    }

    public void clearAll() {
        activeTokens.clear();
    }

    private void pruneExpired() {
        Instant now = clock.instant();
        activeTokens.entrySet().removeIf(item -> !now.isBefore(item.getValue().expiresAt()));
    }

    private record TokenEntry(Long userId, Instant expiresAt) {
    }
}
