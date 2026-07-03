package com.explorenext.booking.finance.resolver;

import com.explorenext.booking.finance.spi.PaymentSourceResolver;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

final class PaymentQuoteSupport {
    private PaymentQuoteSupport() {}

    static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    static PaymentSourceResolver.OrderQuote accommodationQuote(
            UUID bookingId,
            UUID userId,
            UUID partnerId,
            String currency,
            String description,
            BigDecimal subtotal,
            String couponCode,
            BigDecimal couponAmount,
            BigDecimal platformFee,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            BigDecimal gstPercent) {
        return new PaymentSourceResolver.OrderQuote(
                bookingId,
                userId,
                partnerId,
                currency,
                description,
                List.of(new PaymentSourceResolver.LineItem(description, 1, subtotal, subtotal, "BOOKING")),
                subtotal,
                couponCode,
                nz(couponAmount),
                nz(platformFee),
                nz(taxAmount),
                nz(totalAmount),
                gstPercent);
    }

    static PaymentSourceResolver.OrderQuote transportQuote(
            UUID bookingId,
            UUID userId,
            UUID partnerId,
            String currency,
            String description,
            BigDecimal subtotal,
            String couponCode,
            BigDecimal couponAmount,
            BigDecimal platformFee,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            BigDecimal gstPercent) {
        return new PaymentSourceResolver.OrderQuote(
                bookingId,
                userId,
                partnerId,
                currency,
                description,
                List.of(new PaymentSourceResolver.LineItem(description, 1, subtotal, subtotal, "FARE")),
                subtotal,
                couponCode,
                nz(couponAmount),
                nz(platformFee),
                nz(taxAmount),
                nz(totalAmount),
                gstPercent);
    }
}
