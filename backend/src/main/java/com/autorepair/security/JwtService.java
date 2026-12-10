package com.autorepair.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Service
public class JwtService {
    public static final String TOKEN_TYPE_ACCESS = "ACCESS";
    public static final String TOKEN_TYPE_REFRESH = "REFRESH";

    private final String secret;
    private final long expirationMinutes;
    private final long refreshExpirationMinutes;
    private Key key;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration-minutes}") long expirationMinutes,
                      @Value("${jwt.refresh-expiration-minutes:10080}") long refreshExpirationMinutes) {
        this.secret = secret;
        this.expirationMinutes = expirationMinutes;
        this.refreshExpirationMinutes = refreshExpirationMinutes;
    }

    @PostConstruct
    public void initialize() {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 UTF-8 bytes");
        }
        if (expirationMinutes <= 0 || refreshExpirationMinutes <= 0) {
            throw new IllegalStateException("JWT expiration must be positive");
        }
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(LoginUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(expirationMinutes, ChronoUnit.MINUTES);
        return Jwts.builder()
                .setSubject(String.valueOf(user.getUserId()))
                .claim("tokenVersion", user.getTokenVersion())
                .claim("tokenType", TOKEN_TYPE_ACCESS)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiresAt))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateRefreshToken(LoginUser user, String jti) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(refreshExpirationMinutes, ChronoUnit.MINUTES);
        return Jwts.builder()
                .setId(jti)
                .setSubject(String.valueOf(user.getUserId()))
                .claim("tokenVersion", user.getTokenVersion())
                .claim("tokenType", TOKEN_TYPE_REFRESH)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiresAt))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Jws<Claims> parseToken(String token) throws JwtException {
        return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token);
    }

    public long getExpirationSeconds() {
        return expirationMinutes * 60;
    }

    public long getRefreshExpirationSeconds() {
        return refreshExpirationMinutes * 60;
    }
}
