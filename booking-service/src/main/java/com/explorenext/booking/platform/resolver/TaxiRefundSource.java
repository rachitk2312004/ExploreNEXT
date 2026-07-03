package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.entity.TaxiBooking;
import com.explorenext.booking.enums.RideStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.repository.TaxiBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Computes the policy-based refundable amount for a taxi ride. Unlike accommodation
 * (days-before-check-in), rides use a time-to-pickup policy:
 * full refund if cancelled well before pickup, partial if close, none once the ride starts.
 */
@Component
@RequiredArgsConstructor
public class TaxiRefundSource implements RefundSourceResolver {
    private static final long FULL_REFUND_MINUTES_BEFORE = 60;
    private static final long PARTIAL_REFUND_MINUTES_BEFORE = 15;
    private static final BigDecimal PARTIAL_PERCENT = new BigDecimal("50");

    private final TaxiBookingRepository bookingRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.TAXI;
    }

    @Override
    public RefundQuote quote(UUID bookingId) {
        TaxiBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Ride not found", HttpStatus.NOT_FOUND));

        BigDecimal paid = b.getTotalAmount() == null ? BigDecimal.ZERO : b.getTotalAmount();
        BigDecimal refundable;
        String note;

        if (b.getStatus() == RideStatus.RIDE_STARTED || b.getStatus() == RideStatus.RIDE_COMPLETED) {
            refundable = BigDecimal.ZERO;
            note = "No refund: the ride has already started.";
        } else {
            long minutesToPickup = Duration.between(Instant.now(), b.getScheduledAt()).toMinutes();
            if (minutesToPickup >= FULL_REFUND_MINUTES_BEFORE) {
                refundable = paid;
                note = "Full refund: cancelled " + minutesToPickup + " minute(s) before pickup.";
            } else if (minutesToPickup >= PARTIAL_REFUND_MINUTES_BEFORE) {
                refundable = paid.multiply(PARTIAL_PERCENT).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                note = PARTIAL_PERCENT + "% partial refund: cancelled close to pickup.";
            } else {
                refundable = BigDecimal.ZERO;
                note = "No refund: cancelled within " + PARTIAL_REFUND_MINUTES_BEFORE + " minute(s) of pickup.";
            }
        }
        return new RefundQuote(b.getId(), b.getUserId(), b.getPartnerId(), b.getCurrency(), paid, refundable, note);
    }
}
