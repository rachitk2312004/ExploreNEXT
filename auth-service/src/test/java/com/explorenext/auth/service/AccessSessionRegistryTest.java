package com.explorenext.auth.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.env.MockEnvironment;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccessSessionRegistryTest {

    private AccessSessionRegistry registry;
    private StringRedisTemplate redis;
    private ValueOperations<String, String> ops;
    private MockEnvironment env;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        env = new MockEnvironment();
        env.setActiveProfiles("test");
        redis = mock(StringRedisTemplate.class);
        ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        @SuppressWarnings("unchecked")
        org.springframework.data.redis.core.SetOperations<String, String> setOps =
                mock(org.springframework.data.redis.core.SetOperations.class);
        when(redis.opsForSet()).thenReturn(setOps);
        ObjectProvider<StringRedisTemplate> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(redis);
        registry = new AccessSessionRegistry(provider, env);
    }

    @Test
    void registerAndActive() {
        UUID userId = UUID.randomUUID();
        when(redis.hasKey(AccessSessionRegistry.SESSION_OK_PREFIX + "sess-1")).thenReturn(true);
        registry.register("sess-1", userId, Duration.ofMinutes(15));
        assertTrue(registry.isActive("sess-1"));
        verify(ops).set(eq(AccessSessionRegistry.SESSION_OK_PREFIX + "sess-1"), eq("1"), any(Duration.class));
    }

    @Test
    void revokeMakesSessionInactive() {
        UUID userId = UUID.randomUUID();
        registry.register("sess-2", userId, Duration.ofMinutes(15));
        registry.revoke("sess-2");
        when(redis.hasKey(AccessSessionRegistry.SESSION_OK_PREFIX + "sess-2")).thenReturn(false);
        assertFalse(registry.isActive("sess-2"));
        verify(redis).delete(AccessSessionRegistry.SESSION_OK_PREFIX + "sess-2");
    }

    @Test
    void logoutAllRevokesUserSessions() {
        UUID userId = UUID.randomUUID();
        registry.register("a", userId, Duration.ofMinutes(15));
        registry.register("b", userId, Duration.ofMinutes(15));
        org.springframework.data.redis.core.SetOperations<String, String> setOps = mock(org.springframework.data.redis.core.SetOperations.class);
        when(redis.opsForSet()).thenReturn(setOps);
        when(setOps.members(AccessSessionRegistry.USER_SESSIONS_PREFIX + userId)).thenReturn(java.util.Set.of("a", "b"));
        when(redis.hasKey(AccessSessionRegistry.SESSION_OK_PREFIX + "a")).thenReturn(false);
        when(redis.hasKey(AccessSessionRegistry.SESSION_OK_PREFIX + "b")).thenReturn(false);
        registry.revokeAllForUser(userId);
        assertFalse(registry.isActive("a"));
        assertFalse(registry.isActive("b"));
    }

    @Test
    void prodFailsClosedWhenRedisUnavailableOnCheck() {
        env.setActiveProfiles("prod");
        ObjectProvider<StringRedisTemplate> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);
        AccessSessionRegistry prodRegistry = new AccessSessionRegistry(provider, env);
        assertFalse(prodRegistry.isActive("any"));
    }

    @Test
    void expiredLocalSessionRejected() throws Exception {
        ObjectProvider<StringRedisTemplate> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);
        AccessSessionRegistry localOnly = new AccessSessionRegistry(provider, env);
        localOnly.register("short", UUID.randomUUID(), Duration.ofMillis(1));
        Thread.sleep(20);
        assertFalse(localOnly.isActive("short"));
    }

    @Test
    void multiInstance_localCacheDoesNotOverrideRedisRevoke() {
        // Instance A registered session (local + Redis).
        UUID userId = UUID.randomUUID();
        when(redis.hasKey(AccessSessionRegistry.SESSION_OK_PREFIX + "cross-pod")).thenReturn(true);
        registry.register("cross-pod", userId, Duration.ofMinutes(15));
        assertTrue(registry.isActive("cross-pod"));

        // Instance B revoked in Redis only (this replica still has a local positive).
        when(redis.hasKey(AccessSessionRegistry.SESSION_OK_PREFIX + "cross-pod")).thenReturn(false);
        assertFalse(registry.isActive("cross-pod"),
                "Redis must be authoritative — local map must not short-circuit to true");
    }

    @Test
    void prodFailsClosedOnRedisError() {
        env.setActiveProfiles("prod");
        when(redis.hasKey(anyString())).thenThrow(new RuntimeException("redis down"));
        assertFalse(registry.isActive("sess-x"));
    }
}
