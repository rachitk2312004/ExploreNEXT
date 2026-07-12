package com.explorenext.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which access-token sessions are still valid without a DB hit on every request.
 * <p>
 * Redis keys:
 * <ul>
 *   <li>{@code auth:session:ok:{sessionId}} — present while the session may accept access JWTs</li>
 *   <li>{@code auth:user:sessions:{userId}} — set of session ids for logout-all</li>
 * </ul>
 * In production, Redis is the sole authority for {@link #isActive}. Local maps are a
 * non-prod / Redis-unavailable fallback only — never a positive short-circuit that can
 * outlive a cross-replica revoke.
 */
@Slf4j
@Service
public class AccessSessionRegistry {

    public static final String SESSION_OK_PREFIX = "auth:session:ok:";
    public static final String USER_SESSIONS_PREFIX = "auth:user:sessions:";

    private final ObjectProvider<StringRedisTemplate> redisProvider;
    private final Environment environment;
    private final Map<String, Long> localSessions = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> localUserSessions = new ConcurrentHashMap<>();

    public AccessSessionRegistry(ObjectProvider<StringRedisTemplate> redisProvider, Environment environment) {
        this.redisProvider = redisProvider;
        this.environment = environment;
    }

    public void register(String sessionId, UUID userId, Duration ttl) {
        if (sessionId == null || sessionId.isBlank() || userId == null) {
            return;
        }
        Duration effective = ttl != null && !ttl.isNegative() && !ttl.isZero()
                ? ttl
                : Duration.ofMinutes(16);
        long expiresAt = System.currentTimeMillis() + effective.toMillis();
        // Local copy for non-prod / tests when Redis is mocked or absent.
        localSessions.put(sessionId, expiresAt);
        localUserSessions.computeIfAbsent(userId.toString(), k -> ConcurrentHashMap.newKeySet()).add(sessionId);

        StringRedisTemplate redis = redisProvider.getIfAvailable();
        if (redis != null) {
            try {
                redis.opsForValue().set(SESSION_OK_PREFIX + sessionId, "1", effective);
                String userKey = USER_SESSIONS_PREFIX + userId;
                redis.opsForSet().add(userKey, sessionId);
                redis.expire(userKey, effective.multipliedBy(4).plus(Duration.ofDays(1)));
            } catch (Exception e) {
                if (isProd()) {
                    localSessions.remove(sessionId);
                    throw new IllegalStateException("Failed to register access session in Redis", e);
                }
                log.warn("Redis session register failed, local map active: {}", e.getMessage());
            }
        } else if (isProd()) {
            localSessions.remove(sessionId);
            throw new IllegalStateException("Redis is required in production for access-session registry");
        }
    }

    public void revoke(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return;
        }
        localSessions.remove(sessionId);
        StringRedisTemplate redis = redisProvider.getIfAvailable();
        if (redis != null) {
            try {
                redis.delete(SESSION_OK_PREFIX + sessionId);
            } catch (Exception e) {
                if (isProd()) {
                    throw new IllegalStateException("Failed to revoke access session in Redis", e);
                }
                log.warn("Redis session revoke failed: {}", e.getMessage());
            }
        } else if (isProd()) {
            throw new IllegalStateException("Redis is required in production for access-session revoke");
        }
    }

    public void revokeAllForUser(UUID userId) {
        if (userId == null) {
            return;
        }
        Set<String> local = localUserSessions.remove(userId.toString());
        if (local != null) {
            local.forEach(localSessions::remove);
        }
        StringRedisTemplate redis = redisProvider.getIfAvailable();
        if (redis != null) {
            try {
                String userKey = USER_SESSIONS_PREFIX + userId;
                Set<String> members = redis.opsForSet().members(userKey);
                if (members != null) {
                    for (String sessionId : members) {
                        localSessions.remove(sessionId);
                        redis.delete(SESSION_OK_PREFIX + sessionId);
                    }
                }
                redis.delete(userKey);
            } catch (Exception e) {
                if (isProd()) {
                    throw new IllegalStateException("Failed to revoke all access sessions in Redis", e);
                }
                log.warn("Redis revoke-all failed: {}", e.getMessage());
            }
        } else if (isProd()) {
            throw new IllegalStateException("Redis is required in production for access-session revoke-all");
        }
    }

    /**
     * @return true if the access session is still allowed to authenticate
     */
    public boolean isActive(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return false;
        }

        StringRedisTemplate redis = redisProvider.getIfAvailable();
        if (redis != null) {
            try {
                boolean active = Boolean.TRUE.equals(redis.hasKey(SESSION_OK_PREFIX + sessionId));
                if (!active) {
                    // Drop any stale local positive so non-prod hybrid paths stay consistent.
                    localSessions.remove(sessionId);
                }
                return active;
            } catch (Exception e) {
                if (isProd()) {
                    log.error("Redis session check failed in prod — rejecting token: {}", e.getMessage());
                    return false;
                }
                log.warn("Redis session check failed — falling back to local map: {}", e.getMessage());
                return isLocallyActive(sessionId);
            }
        }

        if (isProd()) {
            log.error("Redis unavailable in prod — rejecting access session");
            return false;
        }
        return isLocallyActive(sessionId);
    }

    private boolean isLocallyActive(String sessionId) {
        Long localExpiry = localSessions.get(sessionId);
        if (localExpiry == null) {
            return false;
        }
        if (localExpiry >= System.currentTimeMillis()) {
            return true;
        }
        localSessions.remove(sessionId);
        return false;
    }

    private boolean isProd() {
        return Arrays.asList(environment.getActiveProfiles()).contains("prod");
    }
}
