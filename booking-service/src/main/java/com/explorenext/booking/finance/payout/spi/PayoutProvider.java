package com.explorenext.booking.finance.payout.spi;

import java.math.BigDecimal;
import java.util.UUID;

/** SPI for partner payout rails (bank transfer, RazorpayX, etc.). */
public interface PayoutProvider {
    String providerId();

    /**
     * Whether this rail may execute withdrawals. Unavailable rails must not mark payouts PAID.
     */
    default boolean isAvailable() {
        return true;
    }

    PayoutResult initiatePayout(PayoutRequest request);

    record PayoutRequest(
            UUID payoutId,
            UUID partnerId,
            BigDecimal amount,
            String currency,
            String accountReference,
            String idempotencyKey
    ) {}

    /**
     * @param status Normalized provider status: PAID, PROCESSING, FAILED (case-insensitive).
     *               Only PAID may be treated as a confirmed transfer.
     */
    record PayoutResult(
            String providerPayoutId,
            String bankReference,
            String status
    ) {}
}
