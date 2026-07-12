package com.explorenext.booking.finance.spi;

import java.math.BigDecimal;

/** Provider-side payment or order snapshot used for verification. */
public record PaymentLookupResult(
        String providerPaymentId,
        String providerOrderId,
        String status,
        BigDecimal amount,
        String currency,
        String method
) {}
