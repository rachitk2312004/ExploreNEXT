package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.entity.HotelBooking;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.repository.HotelBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Computes the policy-based refundable amount for a hotel booking using the
 * number of days between the cancellation moment and check-in. The thresholds
 * are configured centrally (app.refund.*) and reused by every vertical.
 */
@Component
@RequiredArgsConstructor
public class HotelRefundSource implements RefundSourceResolver {
    private final HotelBookingRepository bookingRepository;
    private final AppProperties props;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.HOTEL;
    }

    @Override
    public RefundQuote quote(UUID bookingId) {
        HotelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));

        BigDecimal paid = b.getTotalAmount() == null ? BigDecimal.ZERO : b.getTotalAmount();
        long daysToCheckIn = ChronoUnit.DAYS.between(LocalDate.now(), b.getCheckIn());

        AppProperties.RefundProperties cfg = props.getRefund();
        BigDecimal refundable;
        String note;
        if (daysToCheckIn >= cfg.getFullRefundDaysBefore()) {
            refundable = paid;
            note = "Full refund: cancelled " + daysToCheckIn + " day(s) before check-in.";
        } else if (daysToCheckIn >= cfg.getPartialRefundDaysBefore()) {
            refundable = paid.multiply(cfg.getPartialRefundPercent())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            note = cfg.getPartialRefundPercent() + "% partial refund: cancelled " + daysToCheckIn + " day(s) before check-in.";
        } else {
            refundable = BigDecimal.ZERO;
            note = "No refund: cancelled within " + cfg.getPartialRefundDaysBefore() + " day(s) of check-in.";
        }

        return new RefundQuote(b.getId(), b.getUserId(), b.getPartnerId(), b.getCurrency(), paid, refundable, note);
    }
}
