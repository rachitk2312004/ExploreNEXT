package com.explorenext.booking.finance.spi;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public record PaymentIntentRequest(
        UUID orderId,
        BigDecimal amount,
        String currency,
        String idempotencyKey,
        Map<String, String> metadata
) {}
