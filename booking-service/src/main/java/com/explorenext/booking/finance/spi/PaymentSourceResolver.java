package com.explorenext.booking.finance.spi;

import com.explorenext.booking.platform.enums.PlatformEntityType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * SPI implemented per booking-capable vertical so the reusable payment service
 * can quote an order from a booking without depending on any vertical's model.
 */
public interface PaymentSourceResolver {
    PlatformEntityType entityType();

    OrderQuote quote(UUID bookingId);

    record OrderQuote(
            UUID bookingId,
            UUID userId,
            UUID partnerId,
            String currency,
            String description,
            List<LineItem> items,
            BigDecimal subtotal,
            String couponCode,
            BigDecimal couponAmount,
            BigDecimal platformFee,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            BigDecimal gstPercent
    ) {}

    record LineItem(
            String label,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal amount,
            String itemType
    ) {}
}
