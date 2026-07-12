package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.HotelBookingRequest;
import com.explorenext.booking.dto.response.HotelBookingResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PriceBreakdownResponse;
import com.explorenext.booking.entity.Hotel;
import com.explorenext.booking.entity.HotelBooking;
import com.explorenext.booking.entity.HotelRoom;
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
import com.explorenext.booking.repository.HotelBookingRepository;
import com.explorenext.booking.repository.HotelRoomRepository;
import com.explorenext.booking.repository.PartnerSettingsRepository;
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
 * Hotel booking lifecycle + transactional inventory. A pessimistic lock on the
 * room row serializes concurrent bookings, preventing double-booking / overbooking.
 * Inventory is derived from active bookings, so cancellation/expiry restores it.
 */
@Service
@RequiredArgsConstructor
public class HotelBookingService {
    private final HotelBookingRepository bookingRepository;
    private final HotelRoomRepository roomRepository;
    private final HotelPricingService pricingService;
    private final HotelAvailabilityService availabilityService;
    private final PartnerSettingsRepository settingsRepository;
    private final NotificationService notificationService;
    private final HotelMapper mapper;
    private final AppProperties props;
    private final BookingCheckoutService bookingCheckoutService;
    private final BookingIdempotencyService bookingIdempotencyService;
    private final ObjectProvider<CancellationRefundService> cancellationRefundService;

    @Transactional
    public HotelBookingResponse create(UUID userId, HotelBookingRequest req) {
        String idempotencyKey = bookingIdempotencyService.requireKey(req.getIdempotencyKey());
        String fingerprint = BookingIdempotencyService.fingerprint(
                req.getRoomId(), req.getCheckIn(), req.getCheckOut(), req.getRooms(), req.getGuests(),
                req.getExtraBeds(), req.getCouponCode());
        var replayId = bookingIdempotencyService.findReplayBookingId(
                userId, BookingIdempotencyService.OP_HOTEL_CREATE, idempotencyKey, fingerprint);
        if (replayId.isPresent()) {
            return responseWithCheckout(replayId.get(), userId);
        }

        if (req.getCheckIn().isBefore(LocalDate.now())) {
            throw new BookingException("Check-in cannot be in the past", HttpStatus.BAD_REQUEST);
        }
        // Pessimistic lock to serialize concurrent bookings for this room type.
        HotelRoom room = roomRepository.findByIdForUpdate(req.getRoomId())
                .orElseThrow(() -> new BookingException("Room not found", HttpStatus.NOT_FOUND));
        if (!room.isActive()) {
            throw new BookingException("Room is not available for booking", HttpStatus.CONFLICT);
        }
        Hotel hotel = room.getHotel();
        if (hotel.isDeleted() || hotel.getStatus() != PropertyStatus.APPROVED) {
            throw new BookingException("Hotel is not open for bookings", HttpStatus.CONFLICT);
        }

        int rooms = req.getRooms();
        validateGuests(room, rooms, req.getGuests(), req.getExtraBeds());

        // Prevent duplicate submissions: same user, room, dates already held.
        boolean duplicate = bookingRepository.existsActiveForGuest(
                userId, room.getId(), req.getCheckIn(), req.getCheckOut(),
                List.of(HotelBookingStatus.PENDING, HotelBookingStatus.CONFIRMED, HotelBookingStatus.CHECKED_IN));
        if (duplicate) {
            throw new BookingException("You already have an active booking for these dates", HttpStatus.CONFLICT);
        }

        availabilityService.ensureAvailable(room, req.getCheckIn(), req.getCheckOut(), rooms);

        PriceBreakdownResponse price = pricingService.quote(room, req.getCheckIn(), req.getCheckOut(),
                rooms, req.getGuests(), req.getExtraBeds(), req.getCouponCode());

        // Always PENDING until payment is captured; inventory held until holdExpiresAt.
        int holdMinutes = props.getPayment().getCheckoutTimeoutMinutes() != null
                ? props.getPayment().getCheckoutTimeoutMinutes()
                : props.getHotel().getHoldMinutes();
        Instant holdExpires = Instant.now().plusSeconds(holdMinutes * 60L);

        HotelBooking booking = HotelBooking.builder()
                .userId(userId)
                .hotelId(hotel.getId())
                .roomId(room.getId())
                .partnerId(hotel.getPartner().getId())
                .status(HotelBookingStatus.PENDING)
                .checkIn(req.getCheckIn())
                .checkOut(req.getCheckOut())
                .nights(price.getNights())
                .roomsCount(rooms)
                .guestCount(req.getGuests())
                .extraBeds(req.getExtraBeds())
                .guestName(req.getGuestName())
                .guestEmail(req.getGuestEmail())
                .notes(req.getNotes())
                .couponCode(price.getCouponCode())
                .currency(price.getCurrency())
                .roomSubtotal(price.getRoomSubtotal())
                .discountAmount(price.getDiscountAmount())
                .couponAmount(price.getCouponAmount())
                .extraGuestAmount(price.getExtraGuestAmount())
                .extraBedAmount(price.getExtraBedAmount())
                .cleaningFee(price.getCleaningFee())
                .serviceFee(price.getServiceFee())
                .platformFee(price.getPlatformFee())
                .taxAmount(price.getTaxAmount())
                .securityDeposit(price.getSecurityDeposit())
                .totalAmount(price.getTotal())
                .confirmedAt(null)
                .holdExpiresAt(holdExpires)
                .build();
        booking = bookingRepository.save(booking);

        UUID winnerId = bookingIdempotencyService.recordOrReplay(
                userId, BookingIdempotencyService.OP_HOTEL_CREATE, idempotencyKey,
                fingerprint, PlatformEntityType.HOTEL, booking.getId());
        if (!winnerId.equals(booking.getId())) {
            booking.setDeleted(true);
            booking.setDeletedAt(Instant.now());
            bookingRepository.save(booking);
            return responseWithCheckout(winnerId, userId);
        }

        PaymentCheckoutDetails checkout = bookingCheckoutService.startCheckout(
                PlatformEntityType.HOTEL, booking.getId(), userId);
        // Reload in case MOCK provider auto-captured and confirmed the booking.
        booking = bookingRepository.findByIdAndDeletedFalse(booking.getId()).orElse(booking);

        notificationService.notify(hotel.getPartner().getUserId(), NotificationType.NEW_BOOKING,
                "New hotel booking",
                rooms + " × " + room.getName() + " at " + hotel.getName() + " (" + req.getCheckIn() + " → " + req.getCheckOut() + ")",
                booking.getId());
        maybeLowInventory(room, req.getCheckIn(), req.getCheckOut(), hotel);

        return mapper.toBooking(booking, hotel.getName(), room.getName(), checkout);
    }

    private HotelBookingResponse responseWithCheckout(UUID bookingId, UUID userId) {
        HotelBooking booking = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw new BookingException("Not your booking", HttpStatus.FORBIDDEN);
        }
        PaymentCheckoutDetails checkout = bookingCheckoutService.startCheckout(
                PlatformEntityType.HOTEL, bookingId, userId);
        return toResponse(booking).toBuilder().checkout(checkout).build();
    }

    @Transactional
    public HotelBookingResponse partnerConfirm(Partner partner, UUID bookingId) {
        HotelBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != HotelBookingStatus.PENDING) {
            throw new BookingException("Only pending bookings can be confirmed", HttpStatus.BAD_REQUEST);
        }
        bookingCheckoutService.requireCapturedPayment(PlatformEntityType.HOTEL, bookingId);
        b.setStatus(HotelBookingStatus.CONFIRMED);
        b.setConfirmedAt(Instant.now());
        b.setHoldExpiresAt(null);
        bookingRepository.save(b);
        notificationService.notify(b.getUserId(), NotificationType.BOOKING_CONFIRMED,
                "Booking confirmed", "Your stay has been confirmed by the host.", b.getId());
        return toResponse(b);
    }

    @Transactional
    public HotelBookingResponse cancelByGuest(UUID userId, UUID bookingId, String reason) {
        HotelBooking existing = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!existing.getUserId().equals(userId)) {
            throw new BookingException("Not your booking", HttpStatus.FORBIDDEN);
        }
        CancellationResult result = cancellationRefundService.getObject()
                .cancelAsGuest(PlatformEntityType.HOTEL, bookingId, userId, reason);
        HotelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!result.isAlreadyCancelled()) {
            notifyPartner(b, "Booking cancelled", "A guest cancelled their booking.");
        }
        return withRefund(toResponse(b), result);
    }

    @Transactional
    public HotelBookingResponse cancelByPartner(Partner partner, UUID bookingId, String reason) {
        requirePartnerBooking(partner, bookingId);
        CancellationResult result = cancellationRefundService.getObject()
                .cancelAsPartner(PlatformEntityType.HOTEL, bookingId, partner.getUserId(), reason);
        HotelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        return withRefund(toResponse(b), result);
    }

    @Transactional
    public HotelBookingResponse checkIn(Partner partner, UUID bookingId) {
        HotelBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != HotelBookingStatus.CONFIRMED) {
            throw new BookingException("Only confirmed bookings can be checked in", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(HotelBookingStatus.CHECKED_IN);
        b.setCheckedInAt(Instant.now());
        bookingRepository.save(b);
        return toResponse(b);
    }

    @Transactional
    public HotelBookingResponse checkOut(Partner partner, UUID bookingId) {
        HotelBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != HotelBookingStatus.CHECKED_IN) {
            throw new BookingException("Only checked-in bookings can be checked out", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(HotelBookingStatus.CHECKED_OUT);
        b.setCheckedOutAt(Instant.now());
        bookingRepository.save(b);
        return toResponse(b);
    }

    @Transactional
    public int expireStaleHolds() {
        List<HotelBooking> stale = bookingRepository
                .findByStatusAndHoldExpiresAtBeforeAndDeletedFalse(HotelBookingStatus.PENDING, Instant.now());
        for (HotelBooking b : stale) {
            b.setStatus(HotelBookingStatus.EXPIRED);
            bookingRepository.save(b);
        }
        return stale.size();
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    public PageResponse<HotelBookingResponse> myBookings(UUID userId, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, p)
                .map(this::toResponse));
    }

    public PageResponse<HotelBookingResponse> partnerBookings(Partner partner, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(partner.getId(), p)
                .map(this::toResponse));
    }

    public PageResponse<HotelBookingResponse> hotelBookings(UUID hotelId, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByHotelIdAndDeletedFalseOrderByCreatedAtDesc(hotelId, p)
                .map(this::toResponse));
    }

    public HotelBookingResponse getForUser(UUID userId, UUID bookingId) {
        HotelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!b.getUserId().equals(userId)) {
            throw new BookingException("Not your booking", HttpStatus.FORBIDDEN);
        }
        return toResponse(b);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void validateGuests(HotelRoom room, int rooms, int guests, int extraBeds) {
        if (extraBeds > rooms) {
            throw new BookingException("At most one extra bed per room", HttpStatus.BAD_REQUEST);
        }
        int maxGuests = room.getMaxGuests() * rooms + rooms; // allow one extra guest per room
        if (guests > maxGuests) {
            throw new BookingException("Too many guests for " + rooms + " room(s)", HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * Inventory/status cancel only — no refund orchestration.
     *
     * @return true if this call cancelled the booking; false if already cancelled/refunded
     */
    @Transactional
    public boolean cancelInventoryOnly(UUID bookingId, String reason) {
        HotelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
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
        bookingRepository.save(b);
        return true;
    }

    @Transactional
    public void markRefunded(UUID bookingId) {
        HotelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (b.getStatus() == HotelBookingStatus.REFUNDED) {
            return;
        }
        b.setStatus(HotelBookingStatus.REFUNDED);
        bookingRepository.save(b);
    }

    private HotelBooking requirePartnerBooking(Partner partner, UUID bookingId) {
        HotelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!b.getPartnerId().equals(partner.getId())) {
            throw new BookingException("This booking belongs to another partner", HttpStatus.FORBIDDEN);
        }
        return b;
    }

    private void maybeLowInventory(HotelRoom room, LocalDate checkIn, LocalDate checkOut, Hotel hotel) {
        int min = availabilityService.minOpenUnits(room, checkIn, checkOut);
        if (min <= props.getHotel().getLowInventoryThreshold()) {
            notificationService.notify(hotel.getPartner().getUserId(), NotificationType.LOW_INVENTORY,
                    "Low inventory",
                    room.getName() + " has only " + Math.max(0, min) + " room(s) left for " + checkIn + " → " + checkOut,
                    hotel.getId());
        }
    }

    private void notifyPartner(HotelBooking b, String title, String body) {
        roomRepository.findByIdAndDeletedFalse(b.getRoomId()).ifPresent(room ->
                notificationService.notify(room.getHotel().getPartner().getUserId(),
                        NotificationType.BOOKING_CANCELLED, title, body, b.getId()));
    }

    private HotelBookingResponse toResponse(HotelBooking b) {
        HotelRoom room = roomRepository.findById(b.getRoomId()).orElse(null);
        String roomName = room != null ? room.getName() : null;
        String hotelName = room != null ? room.getHotel().getName() : null;
        return mapper.toBooking(b, hotelName, roomName);
    }

    private HotelBookingResponse withRefund(HotelBookingResponse response, CancellationResult result) {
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
