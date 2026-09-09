package com.campus.workstudy.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-expire-minutes:30}")
    private long accessExpireMinutes;

    @Value("${jwt.refresh-expire-days:7}")
    private long refreshExpireDays;

    @Value("${jwt.issuer:work-study-campus}")
    private String issuer;

    private SecretKey key;

    @PostConstruct
    public void init() {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String createAccessToken(Long userId, String userType, String username) {
        return buildToken(userId, userType, username, "access", accessExpireMinutes * 60_000L);
    }

    public String createRefreshToken(Long userId) {
        return buildToken(userId, null, null, "refresh", refreshExpireDays * 24 * 3600_000L);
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

    private String buildToken(Long userId, String userType, String username, String type, long expireMs) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(userId))
                .claim("userType", userType)
                .claim("username", username)
                .claim("type", type)
                .issuedAt(new Date(now))
                .expiration(new Date(now + expireMs))
                .signWith(key)
                .compact();
    }
}
