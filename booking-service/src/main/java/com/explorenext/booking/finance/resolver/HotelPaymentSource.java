package com.explorenext.booking.finance.resolver;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.entity.HotelBooking;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.spi.PaymentSourceResolver;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.repository.HotelBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class HotelPaymentSource implements PaymentSourceResolver {
    private final HotelBookingRepository bookingRepository;
    private final AppProperties props;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.HOTEL;
    }

    @Override
    public OrderQuote quote(UUID bookingId) {
        HotelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        var subtotal = PaymentQuoteSupport.nz(b.getRoomSubtotal());
        var gst = props.getHotel().getGstPercent();
        String desc = "Hotel booking " + b.getCheckIn() + " to " + b.getCheckOut();
        return PaymentQuoteSupport.accommodationQuote(
                b.getId(), b.getUserId(), b.getPartnerId(), b.getCurrency(), desc,
                subtotal, b.getCouponCode(), b.getCouponAmount(), b.getPlatformFee(),
                b.getTaxAmount(), b.getTotalAmount(), gst);
    }
}
