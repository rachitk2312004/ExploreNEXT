package com.explorenext.notification.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;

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
            return !isProd();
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
