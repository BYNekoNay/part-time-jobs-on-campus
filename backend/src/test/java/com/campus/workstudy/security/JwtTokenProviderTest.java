package com.campus.workstudy.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private JwtTokenProvider provider(String secret, String... profiles) {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles(profiles);
        JwtTokenProvider p = new JwtTokenProvider(env);
        org.springframework.test.util.ReflectionTestUtils.setField(p, "secret", secret);
        org.springframework.test.util.ReflectionTestUtils.setField(p, "accessExpireMinutes", 30L);
        org.springframework.test.util.ReflectionTestUtils.setField(p, "refreshExpireDays", 7L);
        org.springframework.test.util.ReflectionTestUtils.setField(p, "issuer", "test");
        return p;
    }

    @Test
    void prodWithoutSecretFailsFast() {
        JwtTokenProvider p = provider("", "prod");
        assertThrows(IllegalStateException.class, p::init);
    }

    @Test
    void shortSecretIsRejected() {
        JwtTokenProvider p = provider("too-short", "prod");
        assertThrows(IllegalStateException.class, p::init);
    }

    @Test
    void devWithoutSecretGeneratesEphemeralKey() {
        JwtTokenProvider p = provider("", "dev");
        assertDoesNotThrow(p::init);
        String token = p.createAccessToken(1L, "STUDENT", "stu", 3L);
        Claims claims = p.parse(token);
        assertEquals("1", claims.getSubject());
        assertEquals(3L, p.tokenVersion(claims));
        assertFalse(p.isRefreshToken(claims));
    }

    @Test
    void validSecretIssuesRefreshToken() {
        JwtTokenProvider p = provider("0123456789abcdef0123456789abcdef", "prod");
        p.init();
        Claims claims = p.parse(p.createRefreshToken(9L));
        assertTrue(p.isRefreshToken(claims));
        assertEquals("9", claims.getSubject());
    }
}
