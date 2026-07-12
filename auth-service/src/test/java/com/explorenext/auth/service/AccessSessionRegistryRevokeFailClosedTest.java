package com.explorenext.auth.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccessSessionRegistryRevokeFailClosedTest {

    @Mock ObjectProvider<StringRedisTemplate> redisProvider;
    @Mock Environment environment;
    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> valueOps;

    @Test
    void revoke_failsClosedInProductionWhenRedisErrors() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});
        when(redisProvider.getIfAvailable()).thenReturn(redis);
        when(redis.delete(anyString())).thenThrow(new RuntimeException("redis down"));

        AccessSessionRegistry registry = new AccessSessionRegistry(redisProvider, environment);

        assertThatThrownBy(() -> registry.revoke("sess-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Redis");
    }

    @Test
    void revokeAll_failsClosedInProductionWhenRedisMissing() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});
        when(redisProvider.getIfAvailable()).thenReturn(null);

        AccessSessionRegistry registry = new AccessSessionRegistry(redisProvider, environment);

        assertThatThrownBy(() -> registry.revokeAllForUser(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class);
    }
}
