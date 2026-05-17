package com.explorenext.auth.service.payment;

import java.util.UUID;

/**
 * Future-ready payment gateway abstraction (Razorpay, Stripe).
 */
public interface PaymentGateway {

    PaymentSession createSubscriptionCheckout(UUID userId, String planId);

    boolean verifyWebhook(String payload, String signature);

    record PaymentSession(String checkoutUrl, String sessionId) {
    }
}
