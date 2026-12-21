package com.campus.workstudy.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Date;

@Component
public class JwtTokenProvider {

    private static final int MIN_SECRET_BYTES = 32;

    @Value("${jwt.secret:}")
    private String secret;

    @Value("${jwt.access-expire-minutes:30}")
    private long accessExpireMinutes;

    @Value("${jwt.refresh-expire-days:7}")
    private long refreshExpireDays;

    @Value("${jwt.issuer:work-study-campus}")
    private String issuer;

    private final Environment environment;

    private SecretKey key;

    public JwtTokenProvider(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void init() {
        String effective = secret;
        if (effective == null || effective.isBlank()) {
            boolean dev = Arrays.asList(environment.getActiveProfiles()).contains("dev");
            if (!dev) {
                throw new IllegalStateException("JWT_SECRET 未配置：生产环境必须通过环境变量注入至少 32 字节的密钥");
            }
            byte[] random = new byte[MIN_SECRET_BYTES];
            new SecureRandom().nextBytes(random);
            effective = java.util.Base64.getEncoder().encodeToString(random);
        }
        byte[] bytes = effective.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET 长度不足：至少需要 " + MIN_SECRET_BYTES + " 字节");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    public String createAccessToken(Long userId, String userType, String username, long tokenVersion) {
        return buildToken(userId, userType, username, "access", tokenVersion, accessExpireMinutes * 60_000L);
    }

    public String createRefreshToken(Long userId) {
        return buildToken(userId, null, null, "refresh", 0L, refreshExpireDays * 24 * 3600_000L);
    }

    public long refreshExpireSeconds() {
        return refreshExpireDays * 24 * 3600L;
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isRefreshToken(Claims claims) {
        return "refresh".equals(claims.get("type", String.class));
    }

    public long tokenVersion(Claims claims) {
        Object tv = claims.get("tv");
        return tv instanceof Number n ? n.longValue() : 0L;
    }

    private String buildToken(Long userId, String userType, String username, String type, long tokenVersion, long expireMs) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(userId))
                .claim("userType", userType)
                .claim("username", username)
                .claim("type", type)
                .claim("tv", tokenVersion)
                .issuedAt(new Date(now))
                .expiration(new Date(now + expireMs))
                .signWith(key)
                .compact();
    }
}