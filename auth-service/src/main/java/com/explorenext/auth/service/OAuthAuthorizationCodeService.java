package com.explorenext.auth.service;

import com.explorenext.auth.dto.response.AuthResponse;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stores short-lived, single-use OAuth authorization codes in Redis.
 * Local in-memory fallback is allowed only outside {@code prod} (tests/dev without Redis).
 */
@Slf4j
@Service
public class OAuthAuthorizationCodeService {

    static final String PREFIX = "oauth:code:";
    static final Duration TTL = Duration.ofSeconds(60);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ObjectProvider<StringRedisTemplate> redisTemplate;
    private final ObjectMapper objectMapper;
    private final Environment environment;
    private final ConcurrentHashMap<String, LocalEntry> localFallback = new ConcurrentHashMap<>();

    public OAuthAuthorizationCodeService(ObjectProvider<StringRedisTemplate> redisTemplate,
                                         ObjectMapper objectMapper,
                                         Environment environment) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.environment = environment;
    }

    public String store(AuthResponse tokens) {
        String code = generateCode();
        String payload;
        try {
            payload = objectMapper.writeValueAsString(tokens);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize OAuth tokens for code exchange", e);
        }

        StringRedisTemplate redis = redisTemplate.getIfAvailable();
        if (redis != null) {
            try {
                redis.opsForValue().set(PREFIX + code, payload, TTL);
                return code;
            } catch (Exception e) {
                if (isProd()) {
                    throw new AuthException(
                            "OAuth temporarily unavailable", ErrorCode.INTERNAL_ERROR, HttpStatus.SERVICE_UNAVAILABLE);
                }
                log.warn("Redis unavailable for OAuth code store, using local fallback: {}", e.getMessage());
            }
        } else if (isProd()) {
            throw new AuthException(
                    "OAuth temporarily unavailable", ErrorCode.INTERNAL_ERROR, HttpStatus.SERVICE_UNAVAILABLE);
        }
        localFallback.put(code, new LocalEntry(payload, Instant.now().plus(TTL)));
        return code;
    }

    public AuthResponse exchange(String code) {
        if (code == null || code.isBlank()) {
            throw new AuthException("Invalid authorization code", ErrorCode.TOKEN_INVALID, HttpStatus.BAD_REQUEST);
        }

        String payload = consume(code);
        if (payload == null) {
            throw new AuthException("Authorization code is invalid or expired", ErrorCode.TOKEN_INVALID, HttpStatus.BAD_REQUEST);
        }
        try {
            return objectMapper.readValue(payload, AuthResponse.class);
        } catch (JsonProcessingException e) {
            throw new AuthException("Authorization code is invalid or expired", ErrorCode.TOKEN_INVALID, HttpStatus.BAD_REQUEST);
        }
    }

    /** Package-visible for tests. */
    void putExpiredLocal(String code, String payload) {
        localFallback.put(code, new LocalEntry(payload, Instant.now().minusSeconds(5)));
    }

    private String consume(String code) {
        StringRedisTemplate redis = redisTemplate.getIfAvailable();
        if (redis != null) {
            try {
                String key = PREFIX + code;
                String payload = redis.opsForValue().getAndDelete(key);
                if (payload != null) {
                    return payload;
                }
            } catch (Exception e) {
                if (isProd()) {
                    throw new AuthException(
                            "OAuth temporarily unavailable", ErrorCode.INTERNAL_ERROR, HttpStatus.SERVICE_UNAVAILABLE);
                }
                log.warn("Redis OAuth code consume failed: {}", e.getMessage());
            }
        }
        LocalEntry local = localFallback.remove(code);
        if (local == null) {
            return null;
        }
        if (Instant.now().isAfter(local.expiresAt())) {
            return null;
        }
        return local.payload();
    }

    private boolean isProd() {
        return Arrays.asList(environment.getActiveProfiles()).contains("prod");
    }

    private static String generateCode() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private record LocalEntry(String payload, Instant expiresAt) {}
}
