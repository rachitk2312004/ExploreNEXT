package com.explorenext.booking.platform.resolver;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.entity.BikeBooking;
import com.explorenext.booking.enums.BikeBookingStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.policy.MobilityRefundPolicy;
import com.explorenext.booking.platform.spi.RefundSourceResolver;
import com.explorenext.booking.repository.BikeBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BikeRefundSource implements RefundSourceResolver {
    private final BikeBookingRepository bookingRepository;
    private final AppProperties props;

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
        boolean started = b.getStatus() == BikeBookingStatus.PICKED_UP || b.getStatus() == BikeBookingStatus.RETURNED;
        long hours = started ? 0 : Duration.between(Instant.now(), b.getPickupAt()).toHours();
        MobilityRefundPolicy.PolicyResult result = new MobilityRefundPolicy(props.getRefund().getBike())
                .evaluate(hours, paid, started);
        return new RefundQuote(b.getId(), b.getUserId(), b.getPartnerId(), b.getCurrency(),
                paid, result.refundableAmount(), result.policyNote());
    }
}
