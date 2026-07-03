package com.explorenext.booking.finance.resolver;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.entity.TaxiBooking;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.spi.PaymentSourceResolver;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.repository.TaxiBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TaxiPaymentSource implements PaymentSourceResolver {
    private final TaxiBookingRepository bookingRepository;
    private final AppProperties props;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.TAXI;
    }

    @Override
    public OrderQuote quote(UUID bookingId) {
        TaxiBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        var subtotal = PaymentQuoteSupport.nz(b.getFareSubtotal());
        var gst = props.getTaxi().getGstPercent();
        String dest = b.getDestinationAddress() != null ? b.getDestinationAddress() : "destination";
        String desc = "Taxi ride " + b.getPickupAddress() + " to " + dest;
        return PaymentQuoteSupport.transportQuote(
                b.getId(), b.getUserId(), b.getPartnerId(), b.getCurrency(), desc,
                subtotal, b.getCouponCode(), b.getCouponAmount(), b.getPlatformFee(),
                b.getTaxAmount(), b.getTotalAmount(), gst);
    }
}
