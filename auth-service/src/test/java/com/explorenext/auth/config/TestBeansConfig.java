package com.explorenext.auth.config;

import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory Redis stand-in for integration tests so access-session validation
 * (Redis-authoritative) works without a real Redis process.
 */
@TestConfiguration
public class TestBeansConfig {

    @Bean
    @Primary
    @SuppressWarnings("unchecked")
    public StringRedisTemplate stringRedisTemplate() {
        Map<String, String> values = new ConcurrentHashMap<>();
        Map<String, Set<String>> sets = new ConcurrentHashMap<>();

        StringRedisTemplate redis = Mockito.mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOps = Mockito.mock(ValueOperations.class);
        SetOperations<String, String> setOps = Mockito.mock(SetOperations.class);

        Mockito.when(redis.opsForValue()).thenReturn(valueOps);
        Mockito.when(redis.opsForSet()).thenReturn(setOps);

        Mockito.doAnswer(inv -> {
            values.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(valueOps).set(Mockito.anyString(), Mockito.anyString());

        Mockito.doAnswer(inv -> {
            values.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(valueOps).set(Mockito.anyString(), Mockito.anyString(), Mockito.any(Duration.class));

        Mockito.when(valueOps.get(Mockito.anyString()))
                .thenAnswer(inv -> values.get(inv.getArgument(0)));

        Mockito.when(redis.hasKey(Mockito.anyString()))
                .thenAnswer(inv -> values.containsKey(inv.getArgument(0)));

        Mockito.when(redis.delete(Mockito.anyString()))
                .thenAnswer(inv -> values.remove(inv.getArgument(0)) != null);

        Mockito.when(setOps.add(Mockito.anyString(), Mockito.any(String[].class)))
                .thenAnswer(inv -> {
                    String key = inv.getArgument(0);
                    Object[] members = inv.getArguments();
                    Set<String> bucket = sets.computeIfAbsent(key, k -> ConcurrentHashMap.newKeySet());
                    long added = 0;
                    for (int i = 1; i < members.length; i++) {
                        if (bucket.add((String) members[i])) {
                            added++;
                        }
                    }
                    return added;
                });

        Mockito.when(setOps.members(Mockito.anyString()))
                .thenAnswer(inv -> sets.getOrDefault(inv.getArgument(0), Set.of()));

        Mockito.when(redis.expire(Mockito.anyString(), Mockito.any(Duration.class))).thenReturn(true);

        return redis;
    }
}
