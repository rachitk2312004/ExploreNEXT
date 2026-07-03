package com.explorenext.booking.finance.resolver;

import com.explorenext.booking.entity.BusBooking;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.spi.PaymentSourceResolver;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.repository.BusBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BusPaymentSource implements PaymentSourceResolver {
    private static final BigDecimal DEFAULT_GST = BigDecimal.valueOf(5);

    private final BusBookingRepository bookingRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.BUS;
    }

    @Override
    public OrderQuote quote(UUID bookingId) {
        BusBooking b = bookingRepository.findById(bookingId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        var subtotal = PaymentQuoteSupport.nz(b.getFareSubtotal());
        var gst = b.getOperator() != null && b.getOperator().getGstPercent() != null
                ? b.getOperator().getGstPercent() : DEFAULT_GST;
        String desc = "Bus booking" + (b.getBoardingPoint() != null ? " from " + b.getBoardingPoint() : "");
        return PaymentQuoteSupport.transportQuote(
                b.getId(), b.getUserId(), b.getPartnerId(), b.getCurrency(), desc,
                subtotal, b.getCouponCode(), b.getCouponAmount(), b.getPlatformFee(),
                b.getTaxAmount(), b.getTotalAmount(), gst);
    }
}
