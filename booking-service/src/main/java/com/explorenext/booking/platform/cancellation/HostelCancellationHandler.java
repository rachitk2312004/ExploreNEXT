package com.explorenext.booking.platform.cancellation;

import com.explorenext.booking.entity.HostelBooking;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.spi.BookingCancellationHandler;
import com.explorenext.booking.repository.HostelBookingRepository;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.service.HostelBookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class HostelCancellationHandler implements BookingCancellationHandler {
    private final HostelBookingRepository bookingRepository;
    private final PartnerRepository partnerRepository;
    private final HostelBookingService bookingService;

    @Override
    public PlatformEntityType entityType() {
        return PlatformEntityType.HOSTEL;
    }

    @Override
    public boolean cancel(UUID bookingId, UUID actorUserId, CancellationActor actor, String reason) {
        HostelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        verifyOwnership(b, actorUserId, actor);
        return bookingService.cancelInventoryOnly(bookingId, reason);
    }

    @Override
    public void markRefunded(UUID bookingId) {
        bookingService.markRefunded(bookingId);
    }

    private void verifyOwnership(HostelBooking b, UUID actorUserId, CancellationActor actor) {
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
