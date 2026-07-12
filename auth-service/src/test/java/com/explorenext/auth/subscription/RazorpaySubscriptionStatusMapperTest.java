package com.explorenext.auth.subscription;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RazorpaySubscriptionStatusMapperTest {

    @Test
    void activeGrantsPremium() {
        var mapped = RazorpaySubscriptionStatusMapper.map("active", false);
        assertEquals(RazorpaySubscriptionStatusMapper.MappedState.ENTITLED_ACTIVE, mapped);
        assertTrue(RazorpaySubscriptionStatusMapper.grantsPremium(mapped));
    }

    @Test
    void createdIsCheckoutPendingWithoutPremium() {
        var mapped = RazorpaySubscriptionStatusMapper.map("created", false);
        assertEquals(RazorpaySubscriptionStatusMapper.MappedState.CHECKOUT_PENDING, mapped);
        assertFalse(RazorpaySubscriptionStatusMapper.grantsPremium(mapped));
    }

    @Test
    void haltedRevokesPremium() {
        var mapped = RazorpaySubscriptionStatusMapper.map("halted", false);
        assertEquals(RazorpaySubscriptionStatusMapper.MappedState.REVOKED, mapped);
        assertFalse(RazorpaySubscriptionStatusMapper.grantsPremium(mapped));
    }

    @Test
    void unknownStatusIsIgnored() {
        var mapped = RazorpaySubscriptionStatusMapper.map("future_status", false);
        assertEquals(RazorpaySubscriptionStatusMapper.MappedState.IGNORED, mapped);
        assertFalse(RazorpaySubscriptionStatusMapper.grantsPremium(mapped));
    }
}
