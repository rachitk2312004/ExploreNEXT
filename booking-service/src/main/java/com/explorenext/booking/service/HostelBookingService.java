package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.HostelBookingRequest;
import com.explorenext.booking.dto.request.HostelQuoteRequest;
import com.explorenext.booking.dto.response.HostelBookingResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PriceBreakdownResponse;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.HostelBookingType;
import com.explorenext.booking.enums.HostelGenderPolicy;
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
import com.explorenext.booking.repository.*;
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
import java.util.stream.Collectors;

/**
 * Hostel booking lifecycle + transactional inventory. A pessimistic lock on the
 * dorm (bed bookings) or private-room row serializes concurrent bookings,
 * preventing double-booking, overbooking, and gender-policy violations.
 */
@Service
@RequiredArgsConstructor
public class HostelBookingService {
    private final HostelBookingRepository bookingRepository;
    private final HostelDormRepository dormRepository;
    private final HostelPrivateRoomRepository privateRoomRepository;
    private final HostelRepository hostelRepository;
    private final HostelAvailabilityService availabilityService;
    private final HostelPricingService pricingService;
    private final PartnerSettingsRepository settingsRepository;
    private final NotificationService notificationService;
    private final HostelMapper mapper;
    private final AppProperties props;
    private final BookingCheckoutService bookingCheckoutService;
    private final BookingIdempotencyService bookingIdempotencyService;
    private final ObjectProvider<CancellationRefundService> cancellationRefundService;

    @Transactional
    public HostelBookingResponse create(UUID userId, HostelBookingRequest req) {
        String idempotencyKey = bookingIdempotencyService.requireKey(req.getIdempotencyKey());
        String fingerprint = BookingIdempotencyService.fingerprint(
                req.getBookingType(), req.getDormId(), req.getPrivateRoomId(),
                req.getCheckIn(), req.getCheckOut(), req.getBeds(), req.getRooms(),
                req.getGuests(), req.getGuestGender(), req.getCouponCode());
        var replayId = bookingIdempotencyService.findReplayBookingId(
                userId, BookingIdempotencyService.OP_HOSTEL_CREATE, idempotencyKey, fingerprint);
        if (replayId.isPresent()) {
            return responseWithCheckout(replayId.get(), userId);
        }

        if (req.getCheckIn().isBefore(LocalDate.now())) {
            throw new BookingException("Check-in cannot be in the past", HttpStatus.BAD_REQUEST);
        }
        if (!req.getCheckOut().isAfter(req.getCheckIn())) {
            throw new BookingException("Check-out must be after check-in", HttpStatus.BAD_REQUEST);
        }
        return req.getBookingType() == HostelBookingType.BED
                ? bookBeds(userId, req, idempotencyKey, fingerprint)
                : bookPrivateRoom(userId, req, idempotencyKey, fingerprint);
    }

    private HostelBookingResponse bookBeds(UUID userId, HostelBookingRequest req,
                                           String idempotencyKey, String fingerprint) {
        if (req.getDormId() == null) {
            throw new BookingException("dormId is required for a bed booking", HttpStatus.BAD_REQUEST);
        }
        HostelDorm dorm = dormRepository.findByIdForUpdate(req.getDormId())
                .orElseThrow(() -> new BookingException("Dorm not found", HttpStatus.NOT_FOUND));
        if (!dorm.isActive()) {
            throw new BookingException("This dorm is not available for booking", HttpStatus.CONFLICT);
        }
        Hostel hostel = dorm.getHostel();
        requireOpenHostel(hostel);
        enforceGenderPolicy(dorm.getGenderPolicy(), req.getGuestGender());

        List<HostelBed> beds = availabilityService.selectAvailableBeds(dorm, req.getCheckIn(), req.getCheckOut(), req.getBeds());
        PriceBreakdownResponse price = pricingService.quoteBed(dorm, req.getCheckIn(), req.getCheckOut(),
                req.getBeds(), req.getCouponCode());
        HostelBooking booking = baseBooking(userId, hostel, req, price);
        booking.setBookingType(HostelBookingType.BED);
        booking.setDormId(dorm.getId());
        booking.setBedsCount(req.getBeds());
        booking.setRoomsCount(0);
        booking.setGuestGender(req.getGuestGender());
        booking.setBedIds(beds.stream().map(b -> b.getId().toString()).collect(Collectors.joining(",")));
        booking = bookingRepository.save(booking);

        availabilityService.holdBeds(booking.getId(), beds, req.getCheckIn(), req.getCheckOut());

        UUID winnerId = bookingIdempotencyService.recordOrReplay(
                userId, BookingIdempotencyService.OP_HOSTEL_CREATE, idempotencyKey,
                fingerprint, PlatformEntityType.HOSTEL, booking.getId());
        if (!winnerId.equals(booking.getId())) {
            availabilityService.releaseBeds(booking.getId());
            booking.setDeleted(true);
            booking.setDeletedAt(Instant.now());
            bookingRepository.save(booking);
            return responseWithCheckout(winnerId, userId);
        }

        PaymentCheckoutDetails checkout = attachCheckout(booking, userId);
        booking = bookingRepository.findByIdAndDeletedFalse(booking.getId()).orElse(booking);

        notificationService.notify(hostel.getPartner().getUserId(), NotificationType.NEW_BOOKING,
                "New hostel booking",
                req.getBeds() + " bed(s) in " + dorm.getName() + " at " + hostel.getName()
                        + " (" + req.getCheckIn() + " → " + req.getCheckOut() + ")", booking.getId());
        maybeLowBeds(dorm, req.getCheckIn(), req.getCheckOut(), hostel);

        return mapper.toBooking(booking, hostel.getName(), dorm.getName(), null).toBuilder().checkout(checkout).build();
    }

    private HostelBookingResponse bookPrivateRoom(UUID userId, HostelBookingRequest req,
                                                  String idempotencyKey, String fingerprint) {
        if (req.getPrivateRoomId() == null) {
            throw new BookingException("privateRoomId is required for a private-room booking", HttpStatus.BAD_REQUEST);
        }
        HostelPrivateRoom room = privateRoomRepository.findByIdForUpdate(req.getPrivateRoomId())
                .orElseThrow(() -> new BookingException("Private room not found", HttpStatus.NOT_FOUND));
        if (!room.isActive()) {
            throw new BookingException("This room is not available for booking", HttpStatus.CONFLICT);
        }
        Hostel hostel = room.getHostel();
        requireOpenHostel(hostel);

        boolean duplicate = bookingRepository.existsActiveForGuestPrivateRoom(userId, room.getId(),
                req.getCheckIn(), req.getCheckOut(),
                List.of(HotelBookingStatus.PENDING, HotelBookingStatus.CONFIRMED, HotelBookingStatus.CHECKED_IN));
        if (duplicate) {
            throw new BookingException("You already have an active booking for these dates", HttpStatus.CONFLICT);
        }

        availabilityService.ensurePrivateRoomAvailable(room, req.getCheckIn(), req.getCheckOut(), req.getRooms());
        PriceBreakdownResponse price = pricingService.quotePrivateRoom(room, req.getCheckIn(), req.getCheckOut(),
                req.getRooms(), req.getGuests(), req.getCouponCode());
        HostelBooking booking = baseBooking(userId, hostel, req, price);
        booking.setBookingType(HostelBookingType.PRIVATE_ROOM);
        booking.setPrivateRoomId(room.getId());
        booking.setRoomsCount(req.getRooms());
        booking.setBedsCount(0);
        booking = bookingRepository.save(booking);

        UUID winnerId = bookingIdempotencyService.recordOrReplay(
                userId, BookingIdempotencyService.OP_HOSTEL_CREATE, idempotencyKey,
                fingerprint, PlatformEntityType.HOSTEL, booking.getId());
        if (!winnerId.equals(booking.getId())) {
            booking.setDeleted(true);
            booking.setDeletedAt(Instant.now());
            bookingRepository.save(booking);
            return responseWithCheckout(winnerId, userId);
        }

        PaymentCheckoutDetails checkout = attachCheckout(booking, userId);
        booking = bookingRepository.findByIdAndDeletedFalse(booking.getId()).orElse(booking);

        notificationService.notify(hostel.getPartner().getUserId(), NotificationType.NEW_BOOKING,
                "New hostel booking",
                req.getRooms() + " × " + room.getName() + " at " + hostel.getName()
                        + " (" + req.getCheckIn() + " → " + req.getCheckOut() + ")", booking.getId());

        return mapper.toBooking(booking, hostel.getName(), null, room.getName()).toBuilder().checkout(checkout).build();
    }

    private HostelBookingResponse responseWithCheckout(UUID bookingId, UUID userId) {
        HostelBooking booking = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw new BookingException("Not your booking", HttpStatus.FORBIDDEN);
        }
        PaymentCheckoutDetails checkout = attachCheckout(booking, userId);
        return toResponse(booking).toBuilder().checkout(checkout).build();
    }

    @Transactional
    public HostelBookingResponse partnerConfirm(Partner partner, UUID bookingId) {
        HostelBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != HotelBookingStatus.PENDING) {
            throw new BookingException("Only pending bookings can be confirmed", HttpStatus.BAD_REQUEST);
        }
        bookingCheckoutService.requireCapturedPayment(PlatformEntityType.HOSTEL, bookingId);
        b.setStatus(HotelBookingStatus.CONFIRMED);
        b.setConfirmedAt(Instant.now());
        b.setHoldExpiresAt(null);
        bookingRepository.save(b);
        notificationService.notify(b.getUserId(), NotificationType.BOOKING_CONFIRMED,
                "Booking confirmed", "Your hostel stay has been confirmed by the host.", b.getId());
        return toResponse(b);
    }

    @Transactional
    public HostelBookingResponse cancelByGuest(UUID userId, UUID bookingId, String reason) {
        HostelBooking existing = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!existing.getUserId().equals(userId)) {
            throw new BookingException("Not your booking", HttpStatus.FORBIDDEN);
        }
        CancellationResult result = cancellationRefundService.getObject()
                .cancelAsGuest(PlatformEntityType.HOSTEL, bookingId, userId, reason);
        HostelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!result.isAlreadyCancelled()) {
            notifyPartner(b, NotificationType.BOOKING_CANCELLED, "Booking cancelled",
                    "A guest cancelled their hostel booking.");
        }
        return withRefund(toResponse(b), result);
    }

    @Transactional
    public HostelBookingResponse cancelByPartner(Partner partner, UUID bookingId, String reason) {
        requirePartnerBooking(partner, bookingId);
        CancellationResult result = cancellationRefundService.getObject()
                .cancelAsPartner(PlatformEntityType.HOSTEL, bookingId, partner.getUserId(), reason);
        HostelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        return withRefund(toResponse(b), result);
    }

    @Transactional
    public HostelBookingResponse checkIn(Partner partner, UUID bookingId) {
        HostelBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != HotelBookingStatus.CONFIRMED) {
            throw new BookingException("Only confirmed bookings can be checked in", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(HotelBookingStatus.CHECKED_IN);
        b.setCheckedInAt(Instant.now());
        bookingRepository.save(b);
        return toResponse(b);
    }

    @Transactional
    public HostelBookingResponse checkOut(Partner partner, UUID bookingId) {
        HostelBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != HotelBookingStatus.CHECKED_IN) {
            throw new BookingException("Only checked-in bookings can be checked out", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(HotelBookingStatus.CHECKED_OUT);
        b.setCheckedOutAt(Instant.now());
        if (b.getBookingType() == HostelBookingType.BED) {
            availabilityService.releaseBeds(b.getId());
        }
        bookingRepository.save(b);
        return toResponse(b);
    }

    @Transactional
    public int expireStaleHolds() {
        List<HostelBooking> stale = bookingRepository
                .findByStatusAndHoldExpiresAtBeforeAndDeletedFalse(HotelBookingStatus.PENDING, Instant.now());
        for (HostelBooking b : stale) {
            b.setStatus(HotelBookingStatus.EXPIRED);
            if (b.getBookingType() == HostelBookingType.BED) {
                availabilityService.releaseBeds(b.getId());
            }
            bookingRepository.save(b);
        }
        return stale.size();
    }

    // ── Pricing quote ───────────────────────────────────────────────────────

    public PriceBreakdownResponse quote(HostelQuoteRequest req) {
        if (req.getBookingType() == HostelBookingType.BED) {
            if (req.getDormId() == null) {
                throw new BookingException("dormId is required for a bed quote", HttpStatus.BAD_REQUEST);
            }
            HostelDorm dorm = dormRepository.findByIdAndDeletedFalse(req.getDormId())
                    .orElseThrow(() -> new BookingException("Dorm not found", HttpStatus.NOT_FOUND));
            return pricingService.quoteBed(dorm, req.getCheckIn(), req.getCheckOut(), req.getBeds(), req.getCouponCode());
        }
        if (req.getPrivateRoomId() == null) {
            throw new BookingException("privateRoomId is required for a private-room quote", HttpStatus.BAD_REQUEST);
        }
        HostelPrivateRoom room = privateRoomRepository.findByIdAndDeletedFalse(req.getPrivateRoomId())
                .orElseThrow(() -> new BookingException("Private room not found", HttpStatus.NOT_FOUND));
        return pricingService.quotePrivateRoom(room, req.getCheckIn(), req.getCheckOut(),
                req.getRooms(), req.getGuests(), req.getCouponCode());
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    public PageResponse<HostelBookingResponse> myBookings(UUID userId, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, p)
                .map(this::toResponse));
    }

    public PageResponse<HostelBookingResponse> partnerBookings(Partner partner, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(partner.getId(), p)
                .map(this::toResponse));
    }

    public PageResponse<HostelBookingResponse> hostelBookings(UUID hostelId, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByHostelIdAndDeletedFalseOrderByCreatedAtDesc(hostelId, p)
                .map(this::toResponse));
    }

    public HostelBookingResponse getForUser(UUID userId, UUID bookingId) {
        HostelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!b.getUserId().equals(userId)) {
            throw new BookingException("Not your booking", HttpStatus.FORBIDDEN);
        }
        return toResponse(b);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private HostelBooking baseBooking(UUID userId, Hostel hostel, HostelBookingRequest req,
                                      PriceBreakdownResponse price) {
        int holdMinutes = props.getPayment().getCheckoutTimeoutMinutes() != null
                ? props.getPayment().getCheckoutTimeoutMinutes()
                : props.getHotel().getHoldMinutes();
        return HostelBooking.builder()
                .userId(userId)
                .hostelId(hostel.getId())
                .partnerId(hostel.getPartner().getId())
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
                .serviceFee(price.getServiceFee())
                .platformFee(price.getPlatformFee())
                .taxAmount(price.getTaxAmount())
                .securityDeposit(price.getSecurityDeposit())
                .totalAmount(price.getTotal())
                .confirmedAt(null)
                .holdExpiresAt(Instant.now().plusSeconds(holdMinutes * 60L))
                .build();
    }

    private PaymentCheckoutDetails attachCheckout(HostelBooking booking, UUID userId) {
        return bookingCheckoutService.startCheckout(PlatformEntityType.HOSTEL, booking.getId(), userId);
    }

    private void requireOpenHostel(Hostel hostel) {
        if (hostel.isDeleted() || hostel.getStatus() != PropertyStatus.APPROVED) {
            throw new BookingException("Hostel is not open for bookings", HttpStatus.CONFLICT);
        }
    }

    private void enforceGenderPolicy(HostelGenderPolicy dormPolicy, HostelGenderPolicy guestGender) {
        if (dormPolicy == null || dormPolicy == HostelGenderPolicy.MIXED) {
            return;
        }
        if (guestGender == null) {
            throw new BookingException("This dorm requires the guest's gender to be specified", HttpStatus.BAD_REQUEST);
        }
        if (guestGender != dormPolicy) {
            throw new BookingException("This is a " + dormPolicy + "-only dorm", HttpStatus.CONFLICT);
        }
    }

    private boolean autoConfirm(UUID partnerId) {
        return settingsRepository.findByPartnerIdAndDeletedFalse(partnerId)
                .map(PartnerSettings::isAutoConfirmBookings).orElse(true);
    }

    @Transactional
    public boolean cancelInventoryOnly(UUID bookingId, String reason) {
        HostelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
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
        if (b.getBookingType() == HostelBookingType.BED) {
            availabilityService.releaseBeds(b.getId());
        }
        bookingRepository.save(b);
        return true;
    }

    @Transactional
    public void markRefunded(UUID bookingId) {
        HostelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (b.getStatus() == HotelBookingStatus.REFUNDED) {
            return;
        }
        b.setStatus(HotelBookingStatus.REFUNDED);
        bookingRepository.save(b);
    }

    private HostelBooking requirePartnerBooking(Partner partner, UUID bookingId) {
        HostelBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!b.getPartnerId().equals(partner.getId())) {
            throw new BookingException("This booking belongs to another partner", HttpStatus.FORBIDDEN);
        }
        return b;
    }

    private void maybeLowBeds(HostelDorm dorm, LocalDate checkIn, LocalDate checkOut, Hostel hostel) {
        int open = availabilityService.openBedCount(dorm, checkIn, checkOut);
        if (open <= props.getHotel().getLowInventoryThreshold()) {
            notificationService.notify(hostel.getPartner().getUserId(), NotificationType.LOW_INVENTORY,
                    "Low bed availability",
                    dorm.getName() + " has only " + Math.max(0, open) + " bed(s) left for " + checkIn + " → " + checkOut,
                    hostel.getId());
        }
    }

    private void notifyPartner(HostelBooking b, NotificationType type, String title, String body) {
        hostelRepository.findByIdAndDeletedFalse(b.getHostelId()).ifPresent(h ->
                notificationService.notify(h.getPartner().getUserId(), type, title, body, b.getId()));
    }

    private HostelBookingResponse toResponse(HostelBooking b) {
        String hostelName = hostelRepository.findById(b.getHostelId()).map(Hostel::getName).orElse(null);
        String dormName = b.getDormId() == null ? null
                : dormRepository.findById(b.getDormId()).map(HostelDorm::getName).orElse(null);
        String roomName = b.getPrivateRoomId() == null ? null
                : privateRoomRepository.findById(b.getPrivateRoomId()).map(HostelPrivateRoom::getName).orElse(null);
        return mapper.toBooking(b, hostelName, dormName, roomName);
    }

    private HostelBookingResponse withRefund(HostelBookingResponse response, CancellationResult result) {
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
