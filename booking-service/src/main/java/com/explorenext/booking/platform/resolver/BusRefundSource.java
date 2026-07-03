package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.entity.BusBooking;
import com.explorenext.booking.enums.BusBookingStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.repository.BusBookingRepository;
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
public class BusRefundSource implements RefundSourceResolver {
    private static final long FULL_REFUND_HOURS_BEFORE = 24;
    private static final long PARTIAL_REFUND_HOURS_BEFORE = 6;
    private static final BigDecimal PARTIAL_PERCENT = new BigDecimal("50");

    private final BusBookingRepository bookingRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.BUS;
    }

    @Override
    public RefundQuote quote(UUID bookingId) {
        BusBooking b = bookingRepository.findById(bookingId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));

        BigDecimal paid = b.getTotalAmount() == null ? BigDecimal.ZERO : b.getTotalAmount();
        BigDecimal refundable;
        String note;

        if (b.getStatus() == BusBookingStatus.BOARDED || b.getStatus() == BusBookingStatus.COMPLETED) {
            refundable = BigDecimal.ZERO;
            note = "No refund: trip has already started or completed.";
        } else {
            long hoursToDeparture = Duration.between(Instant.now(), b.getTrip().getDepartureAt()).toHours();
            if (hoursToDeparture >= FULL_REFUND_HOURS_BEFORE) {
                refundable = paid;
                note = "Full refund: cancelled " + hoursToDeparture + " hour(s) before departure.";
            } else if (hoursToDeparture >= PARTIAL_REFUND_HOURS_BEFORE) {
                refundable = paid.multiply(PARTIAL_PERCENT).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                note = PARTIAL_PERCENT + "% partial refund: cancelled close to departure.";
            } else {
                refundable = BigDecimal.ZERO;
                note = "No refund: cancelled within " + PARTIAL_REFUND_HOURS_BEFORE + " hour(s) of departure.";
            }
        }
        return new RefundQuote(b.getId(), b.getUserId(), b.getPartnerId(), b.getCurrency(), paid, refundable, note);
    }
}
