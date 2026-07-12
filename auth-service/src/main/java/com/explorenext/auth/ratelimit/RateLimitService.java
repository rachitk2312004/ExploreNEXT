package com.explorenext.auth.ratelimit;

import com.explorenext.auth.config.AppProperties;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed-window Redis rate limiter shared across auth-service instances.
 * Account identifiers are hashed before being stored in Redis keys.
 */
@Slf4j
@Service
public class RateLimitService {

    public static final String KEY_PREFIX = "auth:rl:";

    private final ObjectProvider<StringRedisTemplate> redisProvider;
    private final Environment environment;
    private final AppProperties appProperties;

    /** Deterministic in-memory counters for unit tests / non-prod when Redis is absent. */
    private final Map<String, WindowCounter> localCounters = new ConcurrentHashMap<>();

    public RateLimitService(
            ObjectProvider<StringRedisTemplate> redisProvider,
            Environment environment,
            AppProperties appProperties) {
        this.redisProvider = redisProvider;
        this.environment = environment;
        this.appProperties = appProperties;
    }

    public RateLimitDecision check(String bucket, String identity, int limit, int windowSeconds) {
        if (limit <= 0 || windowSeconds <= 0 || identity == null || identity.isBlank()) {
            return RateLimitDecision.allowed(windowSeconds);
        }
        String key = KEY_PREFIX + bucket + ":" + identity;
        StringRedisTemplate redis = redisProvider.getIfAvailable();
        if (redis != null) {
            try {
                Long count = redis.opsForValue().increment(key);
                if (count != null && count == 1L) {
                    redis.expire(key, Duration.ofSeconds(windowSeconds));
                }
                long current = count == null ? 1L : count;
                Long ttl = redis.getExpire(key);
                long retryAfter = ttl != null && ttl > 0 ? ttl : windowSeconds;
                if (current > limit) {
                    return RateLimitDecision.denied(retryAfter);
                }
                return RateLimitDecision.allowed(retryAfter);
            } catch (Exception e) {
                return handleRedisFailure(e, windowSeconds);
            }
        }
        if (failClosed()) {
            throw new AuthException(
                    "Rate limiting temporarily unavailable",
                    ErrorCode.SERVICE_UNAVAILABLE,
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        return checkLocal(key, limit, windowSeconds);
    }

    /**
     * SHA-256 hex of a normalized identity (email / oauth code). Never store raw emails in Redis keys.
     */
    public String hashIdentity(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to hash rate-limit identity", e);
        }
    }

    public void clearLocalForTests() {
        localCounters.clear();
    }

    private RateLimitDecision checkLocal(String key, int limit, int windowSeconds) {
        long now = System.currentTimeMillis();
        WindowCounter counter = localCounters.compute(key, (k, existing) -> {
            if (existing == null || existing.expiresAtMs <= now) {
                return new WindowCounter(now + windowSeconds * 1000L);
            }
            return existing;
        });
        int current = counter.count.incrementAndGet();
        long retryAfter = Math.max(1, (counter.expiresAtMs - now) / 1000);
        if (current > limit) {
            return RateLimitDecision.denied(retryAfter);
        }
        return RateLimitDecision.allowed(retryAfter);
    }

    private RateLimitDecision handleRedisFailure(Exception e, int windowSeconds) {
        if (failClosed()) {
            log.error("Redis rate-limit failure (fail-closed): {}", e.getMessage());
            throw new AuthException(
                    "Rate limiting temporarily unavailable",
                    ErrorCode.SERVICE_UNAVAILABLE,
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        log.warn("Redis rate-limit failure, allowing request: {}", e.getMessage());
        return RateLimitDecision.allowed(windowSeconds);
    }

    private boolean failClosed() {
        Boolean configured = appProperties.getRateLimit().getFailClosed();
        if (configured != null) {
            return configured;
        }
        return Arrays.asList(environment.getActiveProfiles()).contains("prod");
    }

    public record RateLimitDecision(boolean allowed, long retryAfterSeconds) {
        public static RateLimitDecision allowed(long retryAfterSeconds) {
            return new RateLimitDecision(true, Math.max(1, retryAfterSeconds));
        }

        public static RateLimitDecision denied(long retryAfterSeconds) {
            return new RateLimitDecision(false, Math.max(1, retryAfterSeconds));
        }
    }

    private static final class WindowCounter {
        private final AtomicInteger count = new AtomicInteger(0);
        private final long expiresAtMs;

        private WindowCounter(long expiresAtMs) {
            this.expiresAtMs = expiresAtMs;
        }
    }
}
