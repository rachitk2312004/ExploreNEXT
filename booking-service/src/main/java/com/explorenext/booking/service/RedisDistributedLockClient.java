package com.explorenext.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class RedisDistributedLockClient implements DistributedLockClient {
    private final StringRedisTemplate redis;

    @Override
    public boolean tryLock(String key, String value, Duration ttl) {
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, value, ttl));
    }

    @Override
    public void unlock(String key) {
        redis.delete(key);
    }

    @Override
    public boolean isLocked(String key) {
        return Boolean.TRUE.equals(redis.hasKey(key));
    }
}
