package com.explorenext.booking.finance.spi;

import com.explorenext.booking.finance.enums.PaymentProviderType;

import java.math.BigDecimal;

/**
 * SPI for payment gateways. Each provider bean is registered in
 * {@link PaymentProviderRegistry} and selected by {@link PaymentProviderType}.
 */
public interface PaymentProvider {
    PaymentProviderType providerType();

    PaymentIntentResult createPaymentIntent(PaymentIntentRequest request);

    PaymentCaptureResult capturePayment(String providerPaymentId, BigDecimal amount);

    RefundResult refundPayment(String providerPaymentId, BigDecimal amount, String reason);

    /**
     * Idempotent refund. Providers that support idempotency keys must honor
     * {@code idempotencyKey}; others may ignore it and rely on caller-side dedupe.
     */
    default RefundResult refundPayment(String providerPaymentId, BigDecimal amount, String reason,
                                       String idempotencyKey) {
        return refundPayment(providerPaymentId, amount, reason);
    }

    /**
     * Looks up an existing provider refund created under {@code idempotencyKey}
     * (receipt / notes / provider idempotency identity). Used after uncertain outcomes.
     */
    default java.util.Optional<RefundResult> findRefundByIdempotencyKey(String providerPaymentId,
                                                                        String idempotencyKey) {
        return java.util.Optional.empty();
    }

    boolean verifyWebhookSignature(String payload, String signature, String secret);

    WebhookParseResult parseWebhook(String payload);

    /**
     * Verifies the client-side checkout success signature
     * (Razorpay: HMAC-SHA256 of {@code orderId|paymentId}).
     */
    default boolean verifyPaymentSignature(String providerOrderId, String providerPaymentId, String signature) {
        return false;
    }

    default PaymentLookupResult lookupPayment(String providerPaymentId) {
        throw new UnsupportedOperationException(providerType() + " does not support payment lookup");
    }

    default PaymentLookupResult lookupOrder(String providerOrderId) {
        throw new UnsupportedOperationException(providerType() + " does not support order lookup");
    }
}
