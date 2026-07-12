package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.HouseBookingRequest;
import com.explorenext.booking.dto.request.HouseQuoteRequest;
import com.explorenext.booking.dto.response.HouseBookingResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PriceBreakdownResponse;
import com.explorenext.booking.entity.House;
import com.explorenext.booking.entity.HouseBooking;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.HotelBookingStatus;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.checkout.BookingCheckoutService;
import com.explorenext.booking.finance.dto.response.PaymentCheckoutDetails;
import com.explorenext.booking.idempotency.BookingIdempotencyService;
import com.explorenext.booking.platform.dto.CancellationResult;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.CancellationRefundService;
import com.explorenext.booking.repository.HouseBookingRepository;
import com.explorenext.booking.repository.HouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * House booking lifecycle + transactional inventory. A pessimistic lock on the
 * house row serializes concurrent bookings, and the unique house_calendar
 * (house_id, date) constraint makes overlapping/double bookings impossible.
 */
@Service
@RequiredArgsConstructor
public class HouseBookingService {
    private final HouseBookingRepository bookingRepository;
    private final HouseRepository houseRepository;
    private final HouseAvailabilityService availabilityService;
    private final HousePricingService pricingService;
    private final NotificationService notificationService;
    private final HouseMapper mapper;
    private final AppProperties props;
    private final BookingCheckoutService bookingCheckoutService;
    private final BookingIdempotencyService bookingIdempotencyService;
    private final ObjectProvider<CancellationRefundService> cancellationRefundService;

    @Transactional
    public HouseBookingResponse create(UUID userId, HouseBookingRequest req) {
        String idempotencyKey = bookingIdempotencyService.requireKey(req.getIdempotencyKey());
        String fingerprint = BookingIdempotencyService.fingerprint(
                req.getHouseId(), req.getCheckIn(), req.getCheckOut(), req.getGuests(), req.getCouponCode());
        var replayId = bookingIdempotencyService.findReplayBookingId(
                userId, BookingIdempotencyService.OP_HOUSE_CREATE, idempotencyKey, fingerprint);
        if (replayId.isPresent()) {
            return responseWithCheckout(replayId.get(), userId);
        }

        if (req.getCheckIn().isBefore(LocalDate.now())) {
            throw new BookingException("Check-in cannot be in the past", HttpStatus.BAD_REQUEST);
        }
        if (!req.getCheckOut().isAfter(req.getCheckIn())) {
            throw new BookingException("Check-out must be after check-in", HttpStatus.BAD_REQUEST);
        }
        House house = houseRepository.findByIdForUpdate(req.getHouseId())
                .orElseThrow(() -> new BookingException("Property not found", HttpStatus.NOT_FOUND));
        requireOpen(house);
        if (req.getGuests() > house.getMaxGuests()) {
            throw new BookingException("This property accommodates up to " + house.getMaxGuests() + " guest(s)",
                    HttpStatus.BAD_REQUEST);
        }

        boolean duplicate = bookingRepository.existsByUserIdAndHouseIdAndStatusAndDeletedFalse(
                userId, house.getId(), HotelBookingStatus.PENDING)
                || !bookingRepository.findActiveOverlapping(house.getId(), req.getCheckIn(), req.getCheckOut()).stream()
                    .filter(b -> b.getUserId().equals(userId))
                    .toList().isEmpty();
        if (duplicate) {
            throw new BookingException("You already have an active booking for these dates", HttpStatus.CONFLICT);
        }

        availabilityService.ensureAvailable(house, req.getCheckIn(), req.getCheckOut());
        PriceBreakdownResponse price = pricingService.quote(house, req.getCheckIn(), req.getCheckOut(),
                req.getGuests(), req.getCouponCode());
        int holdMinutes = props.getPayment().getCheckoutTimeoutMinutes() != null
                ? props.getPayment().getCheckoutTimeoutMinutes()
                : props.getHotel().getHoldMinutes();

        HouseBooking booking = HouseBooking.builder()
                .userId(userId)
                .houseId(house.getId())
                .partnerId(house.getPartner().getId())
                .status(HotelBookingStatus.PENDING)
                .checkIn(req.getCheckIn())
                .checkOut(req.getCheckOut())
                .nights(price.getNights())
                .guestCount(req.getGuests())
                .guestName(req.getGuestName())
                .guestEmail(req.getGuestEmail())
                .notes(req.getNotes())
                .couponCode(price.getCouponCode())
                .currency(price.getCurrency())
                .roomSubtotal(price.getRoomSubtotal())
                .discountAmount(price.getDiscountAmount())
                .couponAmount(price.getCouponAmount())
                .extraGuestAmount(price.getExtraGuestAmount())
                .cleaningFee(price.getCleaningFee())
                .serviceFee(price.getServiceFee())
                .platformFee(price.getPlatformFee())
                .taxAmount(price.getTaxAmount())
                .securityDeposit(price.getSecurityDeposit())
                .totalAmount(price.getTotal())
                .confirmedAt(null)
                .holdExpiresAt(Instant.now().plusSeconds(holdMinutes * 60L))
                .build();
        booking = bookingRepository.save(booking);

        availabilityService.holdDates(booking.getId(), house.getId(), req.getCheckIn(), req.getCheckOut());

        UUID winnerId = bookingIdempotencyService.recordOrReplay(
                userId, BookingIdempotencyService.OP_HOUSE_CREATE, idempotencyKey,
                fingerprint, PlatformEntityType.HOUSE, booking.getId());
        if (!winnerId.equals(booking.getId())) {
            availabilityService.releaseDates(booking.getId());
            booking.setDeleted(true);
            booking.setDeletedAt(Instant.now());
            bookingRepository.save(booking);
            return responseWithCheckout(winnerId, userId);
        }

        PaymentCheckoutDetails checkout = bookingCheckoutService.startCheckout(
                PlatformEntityType.HOUSE, booking.getId(), userId);
        booking = bookingRepository.findByIdAndDeletedFalse(booking.getId()).orElse(booking);

        notificationService.notify(house.getPartner().getUserId(), NotificationType.NEW_BOOKING,
                "New homestay booking",
                house.getName() + " booked for " + req.getCheckIn() + " → " + req.getCheckOut()
                        + " (" + req.getGuests() + " guest(s))", booking.getId());

        return mapper.toBooking(booking, house.getName()).toBuilder().checkout(checkout).build();
    }

    private HouseBookingResponse responseWithCheckout(UUID bookingId, UUID userId) {
        HouseBooking booking = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw new BookingException("Not your booking", HttpStatus.FORBIDDEN);
        }
        PaymentCheckoutDetails checkout = bookingCheckoutService.startCheckout(
                PlatformEntityType.HOUSE, bookingId, userId);
        return toResponse(booking).toBuilder().checkout(checkout).build();
    }

    @Transactional
    public HouseBookingResponse partnerConfirm(Partner partner, UUID bookingId) {
        HouseBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != HotelBookingStatus.PENDING) {
            throw new BookingException("Only pending bookings can be confirmed", HttpStatus.BAD_REQUEST);
        }
        bookingCheckoutService.requireCapturedPayment(PlatformEntityType.HOUSE, bookingId);
        b.setStatus(HotelBookingStatus.CONFIRMED);
        b.setConfirmedAt(Instant.now());
        b.setHoldExpiresAt(null);
        bookingRepository.save(b);
        notificationService.notify(b.getUserId(), NotificationType.BOOKING_CONFIRMED,
                "Booking confirmed", "Your homestay booking has been confirmed by the host.", b.getId());
        return toResponse(b);
    }

    @Transactional
    public HouseBookingResponse cancelByGuest(UUID userId, UUID bookingId, String reason) {
        HouseBooking existing = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!existing.getUserId().equals(userId)) {
            throw new BookingException("Not your booking", HttpStatus.FORBIDDEN);
        }
        CancellationResult result = cancellationRefundService.getObject()
                .cancelAsGuest(PlatformEntityType.HOUSE, bookingId, userId, reason);
        HouseBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!result.isAlreadyCancelled()) {
            notifyPartner(b, "A guest cancelled their homestay booking.");
        }
        return withRefund(toResponse(b), result);
    }

    @Transactional
    public HouseBookingResponse cancelByPartner(Partner partner, UUID bookingId, String reason) {
        requirePartnerBooking(partner, bookingId);
        CancellationResult result = cancellationRefundService.getObject()
                .cancelAsPartner(PlatformEntityType.HOUSE, bookingId, partner.getUserId(), reason);
        HouseBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        return withRefund(toResponse(b), result);
    }

    @Transactional
    public HouseBookingResponse checkIn(Partner partner, UUID bookingId) {
        HouseBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != HotelBookingStatus.CONFIRMED) {
            throw new BookingException("Only confirmed bookings can be checked in", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(HotelBookingStatus.CHECKED_IN);
        b.setCheckedInAt(Instant.now());
        bookingRepository.save(b);
        return toResponse(b);
    }

    @Transactional
    public HouseBookingResponse checkOut(Partner partner, UUID bookingId) {
        HouseBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != HotelBookingStatus.CHECKED_IN) {
            throw new BookingException("Only checked-in bookings can be checked out", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(HotelBookingStatus.CHECKED_OUT);
        b.setCheckedOutAt(Instant.now());
        availabilityService.releaseDates(b.getId());
        bookingRepository.save(b);
        return toResponse(b);
    }

    @Transactional
    public int expireStaleHolds() {
        List<HouseBooking> stale = bookingRepository
                .findByStatusAndHoldExpiresAtBeforeAndDeletedFalse(HotelBookingStatus.PENDING, Instant.now());
        for (HouseBooking b : stale) {
            b.setStatus(HotelBookingStatus.EXPIRED);
            availabilityService.releaseDates(b.getId());
            bookingRepository.save(b);
        }
        return stale.size();
    }

    // ── Pricing quote ───────────────────────────────────────────────────────

    public PriceBreakdownResponse quote(HouseQuoteRequest req) {
        House house = houseRepository.findByIdAndDeletedFalse(req.getHouseId())
                .orElseThrow(() -> new BookingException("Property not found", HttpStatus.NOT_FOUND));
        return pricingService.quote(house, req.getCheckIn(), req.getCheckOut(), req.getGuests(), req.getCouponCode());
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    public PageResponse<HouseBookingResponse> myBookings(UUID userId, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, p)
                .map(this::toResponse));
    }

    public PageResponse<HouseBookingResponse> partnerBookings(Partner partner, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(partner.getId(), p)
                .map(this::toResponse));
    }

    public PageResponse<HouseBookingResponse> houseBookings(UUID houseId, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByHouseIdAndDeletedFalseOrderByCreatedAtDesc(houseId, p)
                .map(this::toResponse));
    }

    public HouseBookingResponse getForUser(UUID userId, UUID bookingId) {
        HouseBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!b.getUserId().equals(userId)) {
            throw new BookingException("Not your booking", HttpStatus.FORBIDDEN);
        }
        return toResponse(b);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void requireOpen(House house) {
        if (house.isDeleted() || house.getStatus() != PropertyStatus.APPROVED) {
            throw new BookingException("Property is not open for bookings", HttpStatus.CONFLICT);
        }
    }

    @Transactional
    public boolean cancelInventoryOnly(UUID bookingId, String reason) {
        HouseBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (b.getStatus() == HotelBookingStatus.CANCELLED || b.getStatus() == HotelBookingStatus.REFUNDED) {
            return false;
        }
        if (b.getStatus().isTerminated()) {
            throw new BookingException("Booking is already closed", HttpStatus.BAD_REQUEST);
        }
        if (b.getStatus() == HotelBookingStatus.CHECKED_IN) {
            throw new BookingException("Checked-in stays cannot be cancelled", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(HotelBookingStatus.CANCELLED);
        b.setCancelledAt(Instant.now());
        b.setCancellationReason(reason);
        b.setHoldExpiresAt(null);
        availabilityService.releaseDates(b.getId());
        bookingRepository.save(b);
        return true;
    }

    @Transactional
    public void markRefunded(UUID bookingId) {
        HouseBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (b.getStatus() == HotelBookingStatus.REFUNDED) {
            return;
        }
        b.setStatus(HotelBookingStatus.REFUNDED);
        bookingRepository.save(b);
    }

    private HouseBooking requirePartnerBooking(Partner partner, UUID bookingId) {
        HouseBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!b.getPartnerId().equals(partner.getId())) {
            throw new BookingException("This booking belongs to another partner", HttpStatus.FORBIDDEN);
        }
        return b;
    }

    private void notifyPartner(HouseBooking b, String body) {
        houseRepository.findByIdAndDeletedFalse(b.getHouseId()).ifPresent(h ->
                notificationService.notify(h.getPartner().getUserId(), NotificationType.BOOKING_CANCELLED,
                        "Booking cancelled", body, b.getId()));
    }

    private HouseBookingResponse toResponse(HouseBooking b) {
        String houseName = houseRepository.findById(b.getHouseId()).map(House::getName).orElse(null);
        return mapper.toBooking(b, houseName);
    }

    private HouseBookingResponse withRefund(HouseBookingResponse response, CancellationResult result) {
        if (result == null) {
            return response;
        }
        return response.toBuilder()
                .refundId(result.getRefundId())
                .refundStatus(result.getRefundStatus() != null ? result.getRefundStatus().name() : null)
                .refundAmount(result.getRefundAmount())
                .refundPolicyNote(result.getPolicyNote())
                .build();
    }
}
