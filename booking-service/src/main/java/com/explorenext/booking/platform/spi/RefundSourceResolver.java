package com.explorenext.booking.platform.spi;

import com.explorenext.booking.platform.enums.PlatformEntityType;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * SPI implemented per booking-capable vertical so the reusable refund service
 * can read a booking's amount/owner and compute the policy-based refundable
 * amount without depending on any vertical's booking model.
 */
public interface RefundSourceResolver {
    PlatformEntityType entityType();

    /** Resolve booking facts + a policy-computed refundable amount. */
    RefundQuote quote(UUID bookingId);

    /** Immutable view of a booking for refund purposes. */
    record RefundQuote(
            UUID bookingId,
            UUID userId,
            UUID partnerId,
            String currency,
            BigDecimal paidAmount,
            BigDecimal refundableAmount,
            String policyNote
    ) {}
}
