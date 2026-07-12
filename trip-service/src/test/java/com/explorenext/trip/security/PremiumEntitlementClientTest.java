package com.explorenext.trip.security;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PremiumEntitlementClientTest {

    @Test
    void usesCachedValueWhileFresh() {
        AtomicInteger calls = new AtomicInteger();
        PremiumEntitlementClient client = PremiumEntitlementClient.forTesting(true, 60_000, id -> {
            calls.incrementAndGet();
            return true;
        });
        UUID userId = UUID.randomUUID();
        assertTrue(client.isPremiumEntitled(userId));
        assertTrue(client.isPremiumEntitled(userId));
        assertTrue(calls.get() == 1);
    }

    @Test
    void failClosedWhenAuthUnavailableAndCacheExpired() {
        AtomicInteger calls = new AtomicInteger();
        PremiumEntitlementClient client = PremiumEntitlementClient.forTesting(true, 60_000, id -> {
            if (calls.incrementAndGet() == 1) {
                return true;
            }
            throw new RuntimeException("auth-service unavailable");
        });
        UUID userId = UUID.randomUUID();
        assertTrue(client.isPremiumEntitled(userId));

        // Expire the positive cache entry
        client.putCache(userId, true, System.currentTimeMillis() - 1);

        assertFalse(client.isPremiumEntitled(userId));
        assertTrue(calls.get() >= 2);
    }

    @Test
    void neverReusesExpiredPositiveCacheOnFailure() {
        PremiumEntitlementClient client = PremiumEntitlementClient.forTesting(true, 60_000, id -> {
            throw new RuntimeException("down");
        });
        UUID userId = UUID.randomUUID();
        client.putCache(userId, true, System.currentTimeMillis() - 5_000);
        assertFalse(client.isPremiumEntitled(userId));
    }

    @Test
    void remoteFalseDeniesPremium() {
        PremiumEntitlementClient client = PremiumEntitlementClient.forTesting(true, 60_000, id -> false);
        assertFalse(client.isPremiumEntitled(UUID.randomUUID()));
    }
}
