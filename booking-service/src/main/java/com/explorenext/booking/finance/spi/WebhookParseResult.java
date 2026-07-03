package com.explorenext.booking.finance.spi;

import java.math.BigDecimal;

public record WebhookParseResult(
        String eventId,
        String eventType,
        String providerPaymentId,
        String status,
        BigDecimal amount
) {}
