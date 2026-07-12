package com.explorenext.booking.finance.spi;

import java.math.BigDecimal;

/**
 * Result of creating a payment intent / provider order.
 * <p>
 * For Razorpay Checkout: {@code providerOrderId} is the Razorpay order id,
 * {@code checkoutKey} is the public key id, and {@code status} is {@code CREATED}
 * (capture happens after checkout + webhook/verify).
 * For Mock: status is {@code CAPTURED} and capture is completed inline.
 */
public record PaymentIntentResult(
        String providerPaymentId,
        String providerOrderId,
        String clientSecret,
        String status,
        String checkoutKey,
        BigDecimal amount,
        String currency,
        String receipt
) {
    public PaymentIntentResult(String providerPaymentId, String providerOrderId,
                               String clientSecret, String status) {
        this(providerPaymentId, providerOrderId, clientSecret, status, null, null, null, null);
    }

    public boolean isImmediatelyCaptured() {
        return status != null && "CAPTURED".equalsIgnoreCase(status);
    }
}
