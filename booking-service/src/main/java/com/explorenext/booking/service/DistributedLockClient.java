package com.explorenext.booking.service;

import java.time.Duration;

public interface DistributedLockClient {
    boolean tryLock(String key, String value, Duration ttl);
    void unlock(String key);
    boolean isLocked(String key);
}
