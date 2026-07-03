package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.entity.HostelBooking;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.repository.HostelBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Computes the policy-based refundable amount for a hostel booking, reusing the
 * centrally configured refund thresholds (app.refund.*) shared by every vertical.
 */
@Component
@RequiredArgsConstructor
public class HostelRefundSource implements RefundSourceResolver {
    private final HostelBookingRepository bookingRepository;
    private final AppProperties props;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.HOSTEL;
    }

    @Override
    public RefundQuote quote(UUID bookingId) {
        HostelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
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
