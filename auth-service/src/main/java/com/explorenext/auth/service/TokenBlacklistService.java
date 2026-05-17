package com.explorenext.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis-backed token blacklist for revoked access tokens (future-ready).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final StringRedisTemplate redisTemplate;
    private static final String PREFIX = "token:blacklist:";

    public void blacklist(String tokenJti, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(PREFIX + tokenJti, "1", ttl);
        } catch (Exception e) {
            log.warn("Redis blacklist unavailable: {}", e.getMessage());
        }
    }

    public boolean isBlacklisted(String tokenJti) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(PREFIX + tokenJti));
        } catch (Exception e) {
            log.warn("Redis blacklist check failed: {}", e.getMessage());
            return false;
        }
    }
}
