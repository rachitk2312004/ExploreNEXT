package com.explorenext.booking.finance.resolver;

import com.explorenext.booking.entity.CarBooking;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.spi.PaymentSourceResolver;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.repository.CarBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CarPaymentSource implements PaymentSourceResolver {
    private static final BigDecimal DEFAULT_GST = BigDecimal.valueOf(5);

    private final CarBookingRepository bookingRepository;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.CAR;
    }

    @Override
    public OrderQuote quote(UUID bookingId) {
        CarBooking b = bookingRepository.findById(bookingId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        var subtotal = PaymentQuoteSupport.nz(b.getFareSubtotal());
        var gst = b.getOperator() != null && b.getOperator().getGstPercent() != null
                ? b.getOperator().getGstPercent() : DEFAULT_GST;
        String desc = "Car rental booking";
        return PaymentQuoteSupport.transportQuote(
                b.getId(), b.getUserId(), b.getPartnerId(), b.getCurrency(), desc,
                subtotal, b.getCouponCode(), b.getCouponAmount(), b.getPlatformFee(),
                b.getTaxAmount(), b.getTotalAmount(), gst);
    }
}
