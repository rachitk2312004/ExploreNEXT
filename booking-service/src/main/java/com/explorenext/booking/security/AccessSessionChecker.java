package com.explorenext.booking.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Reads auth-service access-session keys from shared Redis (no DB hit).
 * Key format must match auth-service {@code AccessSessionRegistry.SESSION_OK_PREFIX}.
 */
@Slf4j
@Component
public class AccessSessionChecker {
    public static final String SESSION_OK_PREFIX = "auth:session:ok:";

    private final ObjectProvider<StringRedisTemplate> redisProvider;
    private final Environment environment;

    public AccessSessionChecker(ObjectProvider<StringRedisTemplate> redisProvider, Environment environment) {
        this.redisProvider = redisProvider;
        this.environment = environment;
    }

    public boolean isSessionActive(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return false;
        }
        StringRedisTemplate redis = redisProvider.getIfAvailable();
        if (redis == null) {
            if (isProd()) {
                log.error("Redis unavailable — rejecting access token (session check)");
                return false;
            }
            // Local/test without Redis: allow signature-valid tokens (dev convenience).
            return true;
        }
        try {
            return Boolean.TRUE.equals(redis.hasKey(SESSION_OK_PREFIX + sessionId));
        } catch (Exception e) {
            if (isProd()) {
                log.error("Redis session check failed — rejecting token: {}", e.getMessage());
                return false;
            }
            log.warn("Redis session check failed — allowing token in non-prod: {}", e.getMessage());
            return true;
        }
    }

    private boolean isProd() {
        return Arrays.asList(environment.getActiveProfiles()).contains("prod");
    }
}
