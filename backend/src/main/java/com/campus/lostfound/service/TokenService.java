package com.campus.lostfound.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

/**
 * 登录令牌：随机 token 存 Redis，7 天过期。
 * Redis 不可用时降级为不校验（仅影响 /me 接口），不影响登录返回。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private static final String KEY_PREFIX = "lf:token:";
    private static final Duration TTL = Duration.ofDays(7);

    private final StringRedisTemplate redis;

    public String issue(Long userId) {
        String token = UUID.randomUUID().toString().replace("-", "");
        try {
            redis.opsForValue().set(KEY_PREFIX + token, String.valueOf(userId), TTL);
        } catch (Exception e) {
            log.warn("Redis 不可用，令牌未持久化: {}", e.getMessage());
        }
        return token;
    }

    public Long resolve(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            String value = redis.opsForValue().get(KEY_PREFIX + token);
            return value == null ? null : Long.valueOf(value);
        } catch (Exception e) {
            log.warn("Redis 不可用，无法校验令牌: {}", e.getMessage());
            return null;
        }
    }

    public void revoke(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        try {
            redis.delete(KEY_PREFIX + token);
        } catch (Exception e) {
            log.warn("Redis 不可用，令牌未删除: {}", e.getMessage());
        }
    }
}
