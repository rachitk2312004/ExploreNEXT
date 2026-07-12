package com.explorenext.booking.platform.cancellation;

import com.explorenext.booking.entity.BusBooking;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.BookingCancellationHandler;
import com.explorenext.booking.repository.BusBookingRepository;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.service.BusBookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BusCancellationHandler implements BookingCancellationHandler {
    private final BusBookingRepository bookingRepository;
    private final PartnerRepository partnerRepository;
    private final BusBookingService bookingService;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.BUS;
    }

    @Override
    public boolean cancel(UUID bookingId, UUID actorUserId, CancellationActor actor, String reason) {
        BusBooking b = bookingRepository.findById(bookingId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        verifyOwnership(b, actorUserId, actor);
        boolean tripCascade = reason != null && reason.startsWith("[TRIP_CANCEL]");
        return bookingService.cancelInventoryOnly(bookingId, reason, tripCascade);
    }

    @Override
    public void markRefunded(UUID bookingId) {
        bookingService.markRefunded(bookingId);
    }

    private void verifyOwnership(BusBooking b, UUID actorUserId, CancellationActor actor) {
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
                throw new BookingException("You do not own this booking", HttpStatus.FORBIDDEN);
            }
        }
    }
}
