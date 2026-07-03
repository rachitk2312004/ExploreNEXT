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

    boolean verifyWebhookSignature(String payload, String signature, String secret);

    WebhookParseResult parseWebhook(String payload);
}
