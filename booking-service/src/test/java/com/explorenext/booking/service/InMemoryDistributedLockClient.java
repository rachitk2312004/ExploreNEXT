package com.explorenext.booking.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Profile("test")
public class InMemoryDistributedLockClient implements DistributedLockClient {
    private final Map<String, Entry> locks = new ConcurrentHashMap<>();

    @Override
    public boolean tryLock(String key, String value, Duration ttl) {
        Instant expires = Instant.now().plus(ttl);
        Entry existing = locks.putIfAbsent(key, new Entry(value, expires));
        if (existing == null) {
            return true;
        }
        if (existing.expiresAt.isBefore(Instant.now())) {
            locks.put(key, new Entry(value, expires));
            return true;
        }
        return false;
    }

    @Override
    public void unlock(String key) {
        locks.remove(key);
    }

    @Override
    public boolean isLocked(String key) {
        Entry entry = locks.get(key);
        if (entry == null) {
            return false;
        }
        if (entry.expiresAt.isBefore(Instant.now())) {
            locks.remove(key);
            return false;
        }
        return true;
    }

    private record Entry(String value, Instant expiresAt) {}
}
