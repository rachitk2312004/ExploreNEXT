package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.BusBookingRequest;
import com.explorenext.booking.dto.request.BusFareQuoteRequest;
import com.explorenext.booking.dto.request.SeatSelectionRequest;
import com.explorenext.booking.dto.response.BusBookingResponse;
import com.explorenext.booking.dto.response.BusFareQuoteResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.BusBookingStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.checkout.BookingCheckoutService;
import com.explorenext.booking.idempotency.BookingIdempotencyService;
import com.explorenext.booking.platform.dto.CancellationResult;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.CancellationRefundService;
import com.explorenext.booking.repository.BusBookingRepository;
import com.explorenext.booking.repository.BusBookingSeatRepository;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusBookingService {
    private final BusBookingRepository bookingRepository;
    private final BusBookingSeatRepository seatRepository;
    private final BusTripService tripService;
    private final BusFareService fareService;
    private final BusMapper mapper;
    private final BookingCheckoutService bookingCheckoutService;
    private final BookingIdempotencyService bookingIdempotencyService;
    private final ObjectProvider<CancellationRefundService> cancellationRefundService;

    public BusFareQuoteResponse quote(BusFareQuoteRequest req) {
        BusTrip trip = tripService.requireBookableTrip(req.getTripId());
        validateSeats(trip, req.getSeats());
        return fareService.toResponse(fareService.compute(trip, req.getSeats(), req.getCouponCode()));
    }

    @Transactional
    public BusBookingResponse book(BusBookingRequest req) {
        UUID userId = SecurityUtils.currentUserId();
        String idempotencyKey = bookingIdempotencyService.requireKey(req.getIdempotencyKey());
        List<String> seatParts = req.getSeats() == null ? List.of() : req.getSeats().stream()
                .map(s -> s.getSeatNumber() + ":" + s.getSeatClass() + ":" + s.getPassengerName())
                .sorted()
                .toList();
        String fingerprint = BookingIdempotencyService.fingerprint(
                req.getTripId(), seatParts, req.getBoardingPoint(), req.getDroppingPoint(),
                req.getCouponCode());
        var replayId = bookingIdempotencyService.findReplayBookingId(
                userId, BookingIdempotencyService.OP_BUS_CREATE, idempotencyKey, fingerprint);
        if (replayId.isPresent()) {
            return responseWithCheckout(replayId.get(), userId);
        }

        BusTrip trip = tripService.requireBookableTrip(req.getTripId());
        validateSeats(trip, req.getSeats());

        if (trip.getAvailableSeats() < req.getSeats().size()) {
            throw new BookingException("Not enough seats available", HttpStatus.CONFLICT);
        }

        Set<String> booked = seatRepository.findBookedSeatNumbers(trip.getId());
        for (SeatSelectionRequest s : req.getSeats()) {
            if (booked.contains(s.getSeatNumber())) {
                throw new BookingException("Seat " + s.getSeatNumber() + " is already booked", HttpStatus.CONFLICT);
            }
        }

        var fare = fareService.compute(trip, req.getSeats(), req.getCouponCode());
        FareBreakdownResponse f = fare.fare();

        BusBooking booking = BusBooking.builder()
                .userId(userId)
                .trip(trip)
                .operator(trip.getOperator())
                .partnerId(trip.getPartnerId())
                .status(BusBookingStatus.REQUESTED)
                .boardingPoint(req.getBoardingPoint())
                .droppingPoint(req.getDroppingPoint())
                .passengerCount(req.getSeats().size())
                .currency(f.getCurrency())
                .baseFare(fare.seatBase())
                .distanceFare(fare.distanceFare())
                .seatClassSurcharge(fare.seatClassSurcharge())
                .weekendSurcharge(fare.weekendSurcharge())
                .seasonalSurcharge(fare.seasonalSurcharge())
                .fareSubtotal(f.getFareSubtotal())
                .couponCode(f.getCouponCode())
                .couponAmount(f.getCouponAmount())
                .platformFee(f.getPlatformFee())
                .taxAmount(f.getTaxAmount())
                .totalAmount(f.getTotal())
                .guestName(req.getGuestName())
                .guestPhone(req.getGuestPhone())
                .notes(req.getNotes())
                .confirmedAt(null)
                .build();

        BusBooking saved = bookingRepository.save(booking);
        List<BusBookingSeat> seatEntities = new ArrayList<>();
        try {
            for (SeatSelectionRequest s : req.getSeats()) {
                seatEntities.add(seatRepository.save(BusBookingSeat.builder()
                        .booking(saved)
                        .tripId(trip.getId())
                        .seatNumber(s.getSeatNumber())
                        .seatClass(s.getSeatClass())
                        .passengerName(s.getPassengerName())
                        .build()));
            }
        } catch (DataIntegrityViolationException e) {
            throw new BookingException("One or more seats were just booked by another guest", HttpStatus.CONFLICT);
        }

        trip.setAvailableSeats(trip.getAvailableSeats() - req.getSeats().size());

        UUID winnerId = bookingIdempotencyService.recordOrReplay(
                userId, BookingIdempotencyService.OP_BUS_CREATE, idempotencyKey,
                fingerprint, PlatformEntityType.BUS, saved.getId());
        if (!winnerId.equals(saved.getId())) {
            seatRepository.deleteByBooking_Id(saved.getId());
            trip.setAvailableSeats(trip.getAvailableSeats() + req.getSeats().size());
            saved.setDeleted(true);
            saved.setDeletedAt(Instant.now());
            bookingRepository.save(saved);
            return responseWithCheckout(winnerId, userId);
        }

        var checkout = bookingCheckoutService.startCheckout(PlatformEntityType.BUS, saved.getId(), userId);
        saved = bookingRepository.findByIdAndDeletedFalse(saved.getId()).orElse(saved);
        return mapper.toBooking(saved, seatEntities).toBuilder().checkout(checkout).build();
    }

    private BusBookingResponse responseWithCheckout(UUID bookingId, UUID userId) {
        BusBooking booking = bookingRepository.findByIdAndUserIdAndDeletedFalse(bookingId, userId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        var seats = seatRepository.findByBooking_Id(bookingId);
        var checkout = bookingCheckoutService.startCheckout(PlatformEntityType.BUS, bookingId, userId);
        return mapper.toBooking(booking, seats).toBuilder().checkout(checkout).build();
    }

    public PageResponse<BusBookingResponse> myBookings(int page, int size) {
        UUID userId = SecurityUtils.currentUserId();
        Pageable p = PageRequest.of(page, Math.min(size, 50), Sort.by("createdAt").descending());
        Page<BusBooking> bookings = bookingRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, p);
        return PageResponse.from(bookings.map(b -> mapper.toBooking(b, seatRepository.findByBooking_Id(b.getId()))));
    }

    @Transactional
    public BusBookingResponse cancel(UUID bookingId, String reason) {
        UUID userId = SecurityUtils.currentUserId();
        BusBooking existing = bookingRepository.findByIdAndUserIdAndDeletedFalse(bookingId, userId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        CancellationResult result = cancellationRefundService.getObject()
                .cancelAsGuest(PlatformEntityType.BUS, bookingId, userId, reason);
        BusBooking booking = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElse(existing);
        return withRefund(mapper.toBooking(booking, seatRepository.findByBooking_Id(booking.getId())), result);
    }

    @Transactional
    public boolean cancelInventoryOnly(UUID bookingId, String reason) {
        return cancelInventoryOnly(bookingId, reason, false);
    }

    /**
     * @param tripCascade when true (operator cancelled the whole trip), allow cancel even near/after
     *                    departure for active seat-holding bookings; skip already terminal rows.
     */
    @Transactional
    public boolean cancelInventoryOnly(UUID bookingId, String reason, boolean tripCascade) {
        BusBooking booking = bookingRepository.findById(bookingId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (booking.getStatus() == BusBookingStatus.CANCELLED || booking.getStatus() == BusBookingStatus.REFUNDED) {
            return false;
        }
        if (booking.getStatus() == BusBookingStatus.COMPLETED) {
            if (tripCascade) {
                return false;
            }
            throw new BookingException("Booking cannot be cancelled", HttpStatus.BAD_REQUEST);
        }
        if (!booking.getStatus().occupiesSeats()) {
            throw new BookingException("Booking cannot be cancelled", HttpStatus.BAD_REQUEST);
        }
        if (!tripCascade && booking.getTrip().getDepartureAt().isBefore(Instant.now())) {
            throw new BookingException("Cannot cancel after departure", HttpStatus.BAD_REQUEST);
        }

        int seats = booking.getPassengerCount();
        booking.setStatus(BusBookingStatus.CANCELLED);
        booking.setCancelledAt(Instant.now());
        booking.setCancellationReason(reason);
        bookingRepository.save(booking);

        seatRepository.deleteByBooking_Id(bookingId);
        BusTrip trip = booking.getTrip();
        trip.setAvailableSeats(Math.min(trip.getTotalSeats(), trip.getAvailableSeats() + seats));
        return true;
    }

    @Transactional
    public void markRefunded(UUID bookingId) {
        BusBooking booking = bookingRepository.findById(bookingId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (booking.getStatus() == BusBookingStatus.REFUNDED) {
            return;
        }
        booking.setStatus(BusBookingStatus.REFUNDED);
        bookingRepository.save(booking);
    }

    public PageResponse<BusBookingResponse> partnerBookings(Partner partner, int page, int size) {
        List<BusBooking> all = bookingRepository.findByPartnerIdAndDeletedFalse(partner.getId());
        List<BusBookingResponse> mapped = all.stream()
                .sorted(Comparator.comparing(BusBooking::getCreatedAt).reversed())
                .map(b -> mapper.toBooking(b, seatRepository.findByBooking_Id(b.getId())))
                .collect(Collectors.toList());
        int from = Math.min(page * size, mapped.size());
        int to = Math.min(from + size, mapped.size());
        List<BusBookingResponse> slice = mapped.subList(from, to);
        return PageResponse.<BusBookingResponse>builder()
                .content(slice)
                .page(page)
                .size(size)
                .totalElements(mapped.size())
                .totalPages((int) Math.ceil((double) mapped.size() / size))
                .last(to >= mapped.size())
                .build();
    }

    @Transactional
    public BusBookingResponse markBoarded(Partner partner, UUID bookingId) {
        BusBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != BusBookingStatus.CONFIRMED) {
            throw new BookingException("Only confirmed bookings can be boarded", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(BusBookingStatus.BOARDED);
        b.setBoardedAt(Instant.now());
        return mapper.toBooking(bookingRepository.save(b), seatRepository.findByBooking_Id(b.getId()));
    }

    @Transactional
    public BusBookingResponse markCompleted(Partner partner, UUID bookingId) {
        BusBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != BusBookingStatus.BOARDED && b.getStatus() != BusBookingStatus.CONFIRMED) {
            throw new BookingException("Booking is not in progress", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(BusBookingStatus.COMPLETED);
        b.setCompletedAt(Instant.now());
        return mapper.toBooking(bookingRepository.save(b), seatRepository.findByBooking_Id(b.getId()));
    }

    private BusBooking requirePartnerBooking(Partner partner, UUID bookingId) {
        BusBooking b = bookingRepository.findById(bookingId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!b.getPartnerId().equals(partner.getId())) {
            throw new BookingException("You do not own this booking", HttpStatus.FORBIDDEN);
        }
        return b;
    }

    private void validateSeats(BusTrip trip, List<SeatSelectionRequest> seats) {
        if (seats == null || seats.isEmpty()) {
            throw new BookingException("Select at least one seat", HttpStatus.BAD_REQUEST);
        }
        Set<String> valid = seatRepository.findBookedSeatNumbers(trip.getId());
        // valid layout numbers from bus JSON - simplified: allow any non-blank seat number up to capacity
        if (seats.size() > trip.getAvailableSeats()) {
            throw new BookingException("Too many seats selected", HttpStatus.BAD_REQUEST);
        }
    }

    private BusBookingResponse withRefund(BusBookingResponse response, CancellationResult result) {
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
