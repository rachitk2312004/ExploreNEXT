package com.explorenext.booking.platform.cancellation;

import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.TaxiBooking;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.BookingCancellationHandler;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.repository.TaxiBookingRepository;
import com.explorenext.booking.service.TaxiBookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TaxiCancellationHandler implements BookingCancellationHandler {
    private final TaxiBookingRepository bookingRepository;
    private final PartnerRepository partnerRepository;
    private final TaxiBookingService bookingService;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.TAXI;
    }

    @Override
    public boolean cancel(UUID bookingId, UUID actorUserId, CancellationActor actor, String reason) {
        TaxiBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Ride not found", HttpStatus.NOT_FOUND));
        verifyOwnership(b, actorUserId, actor);
        return bookingService.cancelInventoryOnly(bookingId, reason);
    }

    @Override
    public void markRefunded(UUID bookingId) {
        bookingService.markRefunded(bookingId);
    }

    private void verifyOwnership(TaxiBooking b, UUID actorUserId, CancellationActor actor) {
        if (actor == CancellationActor.ADMIN || actor == CancellationActor.SYSTEM) {
            return;
        }
        if (actor == CancellationActor.GUEST) {
            if (!b.getUserId().equals(actorUserId)) {
                throw new BookingException("Not your ride", HttpStatus.FORBIDDEN);
            }
            return;
        }
        if (actor == CancellationActor.PARTNER) {
            Partner partner = partnerRepository.findByUserIdAndDeletedFalse(actorUserId)
                    .orElseThrow(() -> new BookingException("Partner not found", HttpStatus.FORBIDDEN));
            if (!b.getPartnerId().equals(partner.getId())) {
                throw new BookingException("This ride belongs to another operator", HttpStatus.FORBIDDEN);
            }
        }
    }
}
