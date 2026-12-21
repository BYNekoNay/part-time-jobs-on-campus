package com.campus.workstudy.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 令牌版本号存储：登出、改密、冻结账号时自增版本号，旧 access token 立即失效。
 */
@Component
@RequiredArgsConstructor
public class TokenVersionStore {

    private static final String KEY_PREFIX = "auth:token-version:";

    private final StringRedisTemplate stringRedisTemplate;

    public long current(Long userId) {
        String value = stringRedisTemplate.opsForValue().get(KEY_PREFIX + userId);
        if (value == null || value.isBlank()) {
            return 0L;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    public long increment(Long userId) {
        Long value = stringRedisTemplate.opsForValue().increment(KEY_PREFIX + userId);
        return value == null ? 0L : value;
    }
}