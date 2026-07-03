package com.explorenext.booking.finance.spi;

public record PaymentIntentResult(
        String providerPaymentId,
        String providerOrderId,
        String clientSecret,
        String status
) {}
