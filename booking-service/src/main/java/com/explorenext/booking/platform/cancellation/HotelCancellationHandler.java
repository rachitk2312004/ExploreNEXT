package com.explorenext.booking.platform.cancellation;

import com.explorenext.booking.entity.HotelBooking;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.BookingCancellationHandler;
import com.explorenext.booking.repository.HotelBookingRepository;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.service.HotelBookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class HotelCancellationHandler implements BookingCancellationHandler {
    private final HotelBookingRepository bookingRepository;
    private final PartnerRepository partnerRepository;
    private final HotelBookingService bookingService;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.HOTEL;
    }

    @Override
    public boolean cancel(UUID bookingId, UUID actorUserId, CancellationActor actor, String reason) {
        HotelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        verifyOwnership(b, actorUserId, actor);
        return bookingService.cancelInventoryOnly(bookingId, reason);
    }

    @Override
    public void markRefunded(UUID bookingId) {
        bookingService.markRefunded(bookingId);
    }

    private void verifyOwnership(HotelBooking b, UUID actorUserId, CancellationActor actor) {
        if (actor == CancellationActor.ADMIN || actor == CancellationActor.SYSTEM) {
            return;
        }
        if (actor == CancellationActor.GUEST) {
            if (!b.getUserId().equals(actorUserId)) {
                throw new BookingException("Not your booking", HttpStatus.FORBIDDEN);
            }
            return;
        }
        if (actor == CancellationActor.PARTNER) {
            Partner partner = partnerRepository.findByUserIdAndDeletedFalse(actorUserId)
                    .orElseThrow(() -> new BookingException("Partner not found", HttpStatus.FORBIDDEN));
            if (!b.getPartnerId().equals(partner.getId())) {
                throw new BookingException("This booking belongs to another partner", HttpStatus.FORBIDDEN);
            }
        }
    }
}
