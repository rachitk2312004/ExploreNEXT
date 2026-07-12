package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.entity.TaxiBooking;
import com.explorenext.booking.enums.RideStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.policy.MobilityRefundPolicy;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.repository.TaxiBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TaxiRefundSource implements RefundSourceResolver {
    private final TaxiBookingRepository bookingRepository;
    private final AppProperties props;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.TAXI;
    }

    @Override
    public RefundQuote quote(UUID bookingId) {
        TaxiBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Ride not found", HttpStatus.NOT_FOUND));

        BigDecimal paid = b.getTotalAmount() == null ? BigDecimal.ZERO : b.getTotalAmount();
        boolean started = b.getStatus() == RideStatus.RIDE_STARTED || b.getStatus() == RideStatus.RIDE_COMPLETED;
        long minutes = started ? 0 : Duration.between(Instant.now(), b.getScheduledAt()).toMinutes();
        MobilityRefundPolicy.PolicyResult result = new MobilityRefundPolicy(props.getRefund().getTaxi())
                .evaluate(minutes, paid, started);
        return new RefundQuote(b.getId(), b.getUserId(), b.getPartnerId(), b.getCurrency(),
                paid, result.refundableAmount(), result.policyNote());
    }
}
