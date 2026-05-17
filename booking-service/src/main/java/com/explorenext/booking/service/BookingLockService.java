package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingLockService {
    private final DistributedLockClient lockClient;
    private final AppProperties props;

    public String acquireLock(UUID inventoryId, UUID userId) {
        String key = lockKey(inventoryId);
        boolean acquired = lockClient.tryLock(key, userId.toString(),
                Duration.ofMinutes(props.getBooking().getLockTtlMinutes()));
        if (acquired) {
            return key;
        }
        throw new BookingException("Inventory is temporarily locked by another booking", HttpStatus.CONFLICT);
    }

    public void releaseLock(String lockKey) {
        if (lockKey != null) {
            lockClient.unlock(lockKey);
        }
    }

    public void releaseLockByInventory(UUID inventoryId) {
        releaseLock(lockKey(inventoryId));
    }

    public boolean isLocked(UUID inventoryId) {
        return lockClient.isLocked(lockKey(inventoryId));
    }

    public String lockKey(UUID inventoryId) {
        return props.getBooking().getLockKeyPrefix() + inventoryId;
    }
}
