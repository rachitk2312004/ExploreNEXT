package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.entity.BikeBooking;
import com.explorenext.booking.enums.BikeBookingStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.repository.BikeBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BikeRefundSource implements RefundSourceResolver {
    private static final long FULL_REFUND_HOURS_BEFORE = 24;
    private static final long PARTIAL_REFUND_HOURS_BEFORE = 6;
    private static final BigDecimal PARTIAL_PERCENT = new BigDecimal("50");

    private final BikeBookingRepository bookingRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.BIKE;
    }

    @Override
    public RefundQuote quote(UUID bookingId) {
        BikeBooking b = bookingRepository.findById(bookingId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));

        BigDecimal paid = b.getTotalAmount() == null ? BigDecimal.ZERO : b.getTotalAmount();
        BigDecimal refundable;
        String note;

        if (b.getStatus() == BikeBookingStatus.PICKED_UP || b.getStatus() == BikeBookingStatus.RETURNED) {
            refundable = BigDecimal.ZERO;
            note = "No refund: rental has already started or completed.";
        } else {
            long hoursToPickup = Duration.between(Instant.now(), b.getPickupAt()).toHours();
            if (hoursToPickup >= FULL_REFUND_HOURS_BEFORE) {
                refundable = paid;
                note = "Full refund: cancelled " + hoursToPickup + " hour(s) before pickup.";
            } else if (hoursToPickup >= PARTIAL_REFUND_HOURS_BEFORE) {
                refundable = paid.multiply(PARTIAL_PERCENT).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                note = PARTIAL_PERCENT + "% partial refund: cancelled close to pickup.";
            } else {
                refundable = BigDecimal.ZERO;
                note = "No refund: cancelled within " + PARTIAL_REFUND_HOURS_BEFORE + " hour(s) of pickup.";
            }
        }
        return new RefundQuote(b.getId(), b.getUserId(), b.getPartnerId(), b.getCurrency(), paid, refundable, note);
    }
}
