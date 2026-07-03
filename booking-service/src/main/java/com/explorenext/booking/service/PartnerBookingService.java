package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.PartnerBookingPageRequest;
import com.explorenext.booking.dto.request.PartnerBookingStatusRequest;
import com.explorenext.booking.dto.response.BookingResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.Booking;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.BookingStatus;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.enums.PaymentStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerBookingService {
    private final BookingRepository bookingRepository;
    private final InventoryAvailabilityRepository availabilityRepository;
    private final PaymentRepository paymentRepository;
    private final BookingLockService lockService;
    private final BookingMapper mapper;
    private final NotificationService notificationService;
    private final AvailabilitySyncService availabilitySyncService;
    private final PartnerEarningsService partnerEarningsService;

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> list(Partner partner, PartnerBookingPageRequest req) {
        var page = bookingRepository.findByPartner(
                partner.getId(), req.getStatus(), req.normalizedSearch(), req.toPageable());
        return PageResponse.from(page.map(mapper::toPartnerBooking));
    }

    @Transactional(readOnly = true)
    public BookingResponse getById(Partner partner, UUID bookingId) {
        return mapper.toPartnerBooking(requirePartnerBooking(partner, bookingId));
    }

    @Transactional
    public BookingResponse updateStatus(Partner partner, UUID bookingId,
                                        PartnerBookingStatusRequest req, UUID partnerUserId) {
        Booking booking = requirePartnerBooking(partner, bookingId);
        BookingStatus newStatus = req.getStatus();
        BookingStatus current = booking.getStatus();

        validateTransition(current, newStatus);

        switch (newStatus) {
            case CONFIRMED -> confirmBooking(booking);
            case CHECKED_IN -> {
                if (current != BookingStatus.CONFIRMED) {
                    throw new BookingException("Only confirmed bookings can be checked in", HttpStatus.BAD_REQUEST);
                }
                booking.setCheckedInAt(Instant.now());
                booking.setStatus(BookingStatus.CHECKED_IN);
            }
            case CHECKED_OUT -> {
                if (current != BookingStatus.CHECKED_IN) {
                    throw new BookingException("Only checked-in bookings can be checked out", HttpStatus.BAD_REQUEST);
                }
                booking.setCheckedOutAt(Instant.now());
                booking.setStatus(BookingStatus.CHECKED_OUT);
            }
            case CANCELLED -> cancelBooking(booking, req.getReason());
            default -> throw new BookingException("Invalid status transition", HttpStatus.BAD_REQUEST);
        }

        Booking saved = bookingRepository.save(booking);
        if (newStatus == BookingStatus.CONFIRMED) {
            partnerEarningsService.recordEarning(partner, saved);
            notificationService.notify(booking.getUserId(), NotificationType.BOOKING_CONFIRMED,
                    "Booking confirmed", "Your booking has been confirmed by the partner.", saved.getId());
        } else if (newStatus == BookingStatus.CANCELLED) {
            notificationService.notify(booking.getUserId(), NotificationType.BOOKING_CANCELLED,
                    "Booking cancelled", req.getReason() != null ? req.getReason() : "Cancelled by partner", saved.getId());
        }
        availabilitySyncService.publishBookingUpdate(saved.getId(), mapper.toPartnerBooking(saved));
        return mapper.toPartnerBooking(saved);
    }

    private void validateTransition(BookingStatus current, BookingStatus target) {
        if (current == BookingStatus.CANCELLED || current == BookingStatus.EXPIRED) {
            throw new BookingException("Cannot update a " + current + " booking", HttpStatus.BAD_REQUEST);
        }
        if (target == BookingStatus.COMPLETED || target == BookingStatus.PENDING || target == BookingStatus.EXPIRED) {
            throw new BookingException("Partners cannot set status to " + target, HttpStatus.BAD_REQUEST);
        }
    }

    private void confirmBooking(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BookingException("Only pending bookings can be confirmed", HttpStatus.BAD_REQUEST);
        }
        reserveInventoryUnits(booking);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setConfirmedAt(Instant.now());
        if (booking.getLockKey() != null) {
            lockService.releaseLock(booking.getLockKey());
            booking.setLockKey(null);
        }
        if (booking.getPayments().stream().noneMatch(p -> p.getStatus() == PaymentStatus.COMPLETED)) {
            var payment = com.explorenext.booking.entity.Payment.builder()
                    .booking(booking)
                    .amount(booking.getTotalAmount())
                    .status(PaymentStatus.COMPLETED)
                    .paymentMethod("PARTNER_CONFIRM")
                    .transactionRef("PC-" + booking.getId().toString().substring(0, 8))
                    .paidAt(Instant.now())
                    .build();
            booking.getPayments().add(payment);
            paymentRepository.save(payment);
        }
    }

    private void cancelBooking(Booking booking, String reason) {
        if (booking.getStatus() == BookingStatus.PENDING && booking.getLockKey() != null) {
            lockService.releaseLock(booking.getLockKey());
            booking.setLockKey(null);
        } else if (booking.getStatus() == BookingStatus.CONFIRMED
                || booking.getStatus() == BookingStatus.CHECKED_IN) {
            releaseInventoryUnits(booking);
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(Instant.now());
        booking.setCancellationReason(reason);
    }

    private void reserveInventoryUnits(Booking booking) {
        for (var item : booking.getItems()) {
            var slots = availabilityRepository.findAvailableSlots(
                    item.getInventory().getId(), item.getSlotStart(), item.getSlotEnd(), item.getQuantity());
            if (slots.isEmpty()) {
                throw new BookingException("Availability changed — cannot confirm", HttpStatus.CONFLICT);
            }
            var slot = slots.getFirst();
            slot.setBookedUnits(slot.getBookedUnits() + item.getQuantity());
            availabilityRepository.save(slot);
            availabilitySyncService.publishInventorySlots(item.getInventory().getId(),
                    availabilityRepository.findByInventoryIdAndDeletedFalseOrderBySlotStartAsc(item.getInventory().getId()));
        }
    }

    private void releaseInventoryUnits(Booking booking) {
        for (var item : booking.getItems()) {
            availabilityRepository.findByInventoryIdAndDeletedFalseOrderBySlotStartAsc(item.getInventory().getId())
                    .stream()
                    .filter(s -> s.getSlotStart().equals(item.getSlotStart()) && s.getSlotEnd().equals(item.getSlotEnd()))
                    .findFirst()
                    .ifPresent(s -> {
                        s.setBookedUnits(Math.max(0, s.getBookedUnits() - item.getQuantity()));
                        availabilityRepository.save(s);
                    });
        }
    }

    private Booking requirePartnerBooking(Partner partner, UUID bookingId) {
        return bookingRepository.findByIdAndPartnerId(bookingId, partner.getId())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
    }
}
