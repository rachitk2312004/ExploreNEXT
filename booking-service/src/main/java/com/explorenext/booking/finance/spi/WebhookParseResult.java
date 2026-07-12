package com.explorenext.booking.finance.spi;

import java.math.BigDecimal;

public record WebhookParseResult(
        String eventId,
        String eventType,
        String providerPaymentId,
        String providerOrderId,
        String providerRefundId,
        String status,
        BigDecimal amount,
        String currency
) {
    public WebhookParseResult(String eventId, String eventType, String providerPaymentId,
                              String status, BigDecimal amount) {
        this(eventId, eventType, providerPaymentId, null, null, status, amount, null);
    }
}
