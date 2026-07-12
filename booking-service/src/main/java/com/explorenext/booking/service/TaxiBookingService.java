package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.AssignRideRequest;
import com.explorenext.booking.dto.request.FareEstimateRequest;
import com.explorenext.booking.dto.request.TaxiBookingRequest;
import com.explorenext.booking.dto.response.FareEstimateResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.RouteEstimateResponse;
import com.explorenext.booking.dto.response.TaxiBookingResponse;
import com.explorenext.booking.entity.Driver;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.TaxiBooking;
import com.explorenext.booking.entity.TaxiOperator;
import com.explorenext.booking.entity.Vehicle;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.enums.RideStatus;
import com.explorenext.booking.enums.VehicleStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.checkout.BookingCheckoutService;
import com.explorenext.booking.idempotency.BookingIdempotencyService;
import com.explorenext.booking.platform.dto.CancellationResult;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.CancellationRefundService;
import com.explorenext.booking.repository.DriverRepository;
import com.explorenext.booking.repository.TaxiBookingRepository;
import com.explorenext.booking.repository.TaxiOperatorRepository;
import com.explorenext.booking.repository.VehicleRepository;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Taxi ride booking lifecycle + transactional vehicle/driver assignment. A pessimistic
 * lock on the operator row serializes concurrent assignments, and an explicit time-window
 * overlap check prevents double-booking a vehicle or driver.
 */
@Service
@RequiredArgsConstructor
public class TaxiBookingService {
    private static final List<RideStatus> OCCUPYING = List.of(
            RideStatus.ACCEPTED, RideStatus.DRIVER_ASSIGNED, RideStatus.DRIVER_ARRIVING, RideStatus.RIDE_STARTED);

    private final TaxiBookingRepository bookingRepository;
    private final TaxiOperatorRepository operatorRepository;
    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final TaxiFareService fareService;
    private final NotificationService notificationService;
    private final TaxiMapper mapper;
    private final AppProperties props;
    private final BookingCheckoutService bookingCheckoutService;
    private final BookingIdempotencyService bookingIdempotencyService;
    private final ObjectProvider<CancellationRefundService> cancellationRefundService;

    // ── Fare estimate (public) ──────────────────────────────────────────────

    public FareEstimateResponse estimate(FareEstimateRequest req) {
        TaxiOperator operator = requireBookableOperator(req.getOperatorId());
        Vehicle vehicle = fareService.resolveVehicle(operator, req.getVehicleId(), req.getRequestedCategory());
        TaxiFareService.FareComputation c = fareService.compute(operator, vehicle, req.getServiceType(),
                req.getPickupLat(), req.getPickupLng(), req.getDestinationLat(), req.getDestinationLng(),
                req.getDistanceKm(), req.getScheduledAt(), req.getRentalHours(), req.getWaitingMinutes(),
                req.getTollAmount(), req.getCouponCode());
        return FareEstimateResponse.builder()
                .operatorId(operator.getId())
                .vehicleId(vehicle.getId())
                .vehicleName(vehicle.getName())
                .serviceType(req.getServiceType())
                .nightRide(c.nightRide())
                .route(RouteEstimateResponse.builder()
                        .distanceKm(c.route().distanceKm())
                        .durationMinutes(c.route().durationMinutes())
                        .provider(c.route().provider())
                        .build())
                .fare(c.fare())
                .build();
    }

    // ── Booking ────────────────────────────────────────────────────────────

    @Transactional
    public TaxiBookingResponse create(UUID userId, TaxiBookingRequest req) {
        var idempotencyKey = bookingIdempotencyService.requireKey(req.getIdempotencyKey());
        String fingerprint = BookingIdempotencyService.fingerprint(
                req.getOperatorId(), req.getVehicleId(), req.getRequestedCategory(), req.getServiceType(),
                req.getPickupAddress(), req.getPickupLat(), req.getPickupLng(),
                req.getDestinationAddress(), req.getDestinationLat(), req.getDestinationLng(),
                req.getDistanceKm(), req.getScheduledAt(), req.isScheduleNow(), req.getPassengers(),
                req.getRentalHours(), req.getWaitingMinutes(), req.getTollAmount(), req.getCouponCode());
        var replayId = bookingIdempotencyService.findReplayBookingId(
                userId, BookingIdempotencyService.OP_TAXI_CREATE, idempotencyKey, fingerprint);
        if (replayId.isPresent()) {
            return responseWithCheckout(replayId.get(), userId);
        }

        TaxiOperator operator = requireBookableOperator(req.getOperatorId());
        Vehicle vehicle = fareService.resolveVehicle(operator, req.getVehicleId(), req.getRequestedCategory());
        if (req.getPassengers() > vehicle.getSeats()) {
            throw new BookingException("Selected vehicle seats up to " + vehicle.getSeats() + " passenger(s)",
                    HttpStatus.BAD_REQUEST);
        }

        Instant scheduledAt = resolveScheduledAt(req);
        if (scheduledAt.isBefore(Instant.now().minusSeconds(60))) {
            throw new BookingException("Scheduled time cannot be in the past", HttpStatus.BAD_REQUEST);
        }
        if (bookingRepository.existsByUserIdAndOperatorIdAndStatusAndDeletedFalse(
                userId, operator.getId(), RideStatus.REQUESTED)) {
            throw new BookingException("You already have a pending ride request with this operator", HttpStatus.CONFLICT);
        }

        TaxiFareService.FareComputation c = fareService.compute(operator, vehicle, req.getServiceType(),
                req.getPickupLat(), req.getPickupLng(), req.getDestinationLat(), req.getDestinationLng(),
                req.getDistanceKm(), scheduledAt, req.getRentalHours(), req.getWaitingMinutes(),
                req.getTollAmount(), req.getCouponCode());
        FareBreakdownResponse fare = c.fare();

        TaxiBooking booking = TaxiBooking.builder()
                .userId(userId)
                .operatorId(operator.getId())
                .partnerId(operator.getPartner().getId())
                .serviceType(req.getServiceType())
                .requestedCategory(req.getRequestedCategory() != null ? req.getRequestedCategory() : vehicle.getCategory())
                .status(RideStatus.REQUESTED)
                .pickupAddress(req.getPickupAddress())
                .pickupLat(req.getPickupLat())
                .pickupLng(req.getPickupLng())
                .destinationAddress(req.getDestinationAddress())
                .destinationLat(req.getDestinationLat())
                .destinationLng(req.getDestinationLng())
                .scheduledAt(scheduledAt)
                .scheduledNow(req.isScheduleNow() || req.getScheduledAt() == null)
                .passengers(req.getPassengers())
                .rentalHours(req.getRentalHours())
                .estimatedDistanceKm(fare.getDistanceKm())
                .estimatedDurationMinutes(fare.getDurationMinutes())
                .currency(fare.getCurrency())
                .baseFare(fare.getBaseFare())
                .distanceFare(fare.getDistanceFare())
                .timeFare(fare.getTimeFare())
                .surgeMultiplier(fare.getSurgeMultiplier())
                .surgeAmount(fare.getSurgeAmount())
                .nightCharge(fare.getNightCharge())
                .airportCharge(fare.getAirportCharge())
                .waitingCharge(fare.getWaitingCharge())
                .tollAmount(fare.getTollAmount())
                .fareSubtotal(fare.getFareSubtotal())
                .couponCode(fare.getCouponCode())
                .couponAmount(fare.getCouponAmount())
                .platformFee(fare.getPlatformFee())
                .taxAmount(fare.getTaxAmount())
                .totalAmount(fare.getTotal())
                .guestName(req.getGuestName())
                .guestPhone(req.getGuestPhone())
                .notes(req.getNotes())
                .acceptedAt(null)
                .requestExpiresAt(requestExpiry(req))
                .build();
        booking = bookingRepository.save(booking);

        UUID winnerId = bookingIdempotencyService.recordOrReplay(
                userId, BookingIdempotencyService.OP_TAXI_CREATE, idempotencyKey,
                fingerprint, PlatformEntityType.TAXI, booking.getId());
        if (!winnerId.equals(booking.getId())) {
            booking.setDeleted(true);
            booking.setDeletedAt(Instant.now());
            bookingRepository.save(booking);
            return responseWithCheckout(winnerId, userId);
        }

        var checkout = bookingCheckoutService.startCheckout(PlatformEntityType.TAXI, booking.getId(), userId);
        booking = bookingRepository.findByIdAndDeletedFalse(booking.getId()).orElse(booking);

        notificationService.notify(operator.getPartner().getUserId(), NotificationType.NEW_BOOKING,
                "New ride request",
                req.getServiceType() + " from " + req.getPickupAddress(), booking.getId());
        return toResponse(booking).toBuilder().checkout(checkout).build();
    }

    private TaxiBookingResponse responseWithCheckout(UUID bookingId, UUID userId) {
        TaxiBooking booking = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this booking", HttpStatus.FORBIDDEN);
        }
        // startCheckout is idempotent per booking (order + payment key).
        var checkout = bookingCheckoutService.startCheckout(PlatformEntityType.TAXI, bookingId, userId);
        return toResponse(booking).toBuilder().checkout(checkout).build();
    }

    // ── Partner lifecycle transitions ────────────────────────────────────────

    @Transactional
    public TaxiBookingResponse accept(Partner partner, UUID bookingId) {
        TaxiBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != RideStatus.REQUESTED) {
            throw new BookingException("Only requested rides can be accepted", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(RideStatus.ACCEPTED);
        b.setAcceptedAt(Instant.now());
        b.setRequestExpiresAt(null);
        bookingRepository.save(b);
        notifyGuest(b, NotificationType.BOOKING_CONFIRMED, "Ride accepted", "Your ride request was accepted.");
        return toResponse(b);
    }

    @Transactional
    public TaxiBookingResponse assign(Partner partner, UUID bookingId, AssignRideRequest req) {
        TaxiBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != RideStatus.REQUESTED && b.getStatus() != RideStatus.ACCEPTED
                && b.getStatus() != RideStatus.DRIVER_ASSIGNED) {
            throw new BookingException("Ride cannot be (re)assigned in its current state", HttpStatus.BAD_REQUEST);
        }
        // Serialize concurrent assignments for this operator.
        operatorRepository.findByIdForUpdate(b.getOperatorId())
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));

        Vehicle vehicle = vehicleRepository.findByIdAndDeletedFalse(req.getVehicleId())
                .orElseThrow(() -> new BookingException("Vehicle not found", HttpStatus.NOT_FOUND));
        if (!vehicle.getOperator().getId().equals(b.getOperatorId())) {
            throw new BookingException("Vehicle belongs to another operator", HttpStatus.BAD_REQUEST);
        }
        if (vehicle.getStatus() != VehicleStatus.ACTIVE) {
            throw new BookingException("Vehicle is not active", HttpStatus.CONFLICT);
        }
        if (b.getPassengers() > vehicle.getSeats()) {
            throw new BookingException("Vehicle seats up to " + vehicle.getSeats() + " passenger(s)", HttpStatus.BAD_REQUEST);
        }
        Driver driver = driverRepository.findByIdAndDeletedFalse(req.getDriverId())
                .orElseThrow(() -> new BookingException("Driver not found", HttpStatus.NOT_FOUND));
        if (!driver.getOperator().getId().equals(b.getOperatorId())) {
            throw new BookingException("Driver belongs to another operator", HttpStatus.BAD_REQUEST);
        }
        if (!driver.isActive() || !driver.isAvailable()) {
            throw new BookingException("Driver is not available", HttpStatus.CONFLICT);
        }

        ensureNoConflict(b, vehicle.getId(), driver.getId());

        b.setVehicleId(vehicle.getId());
        b.setDriverId(driver.getId());
        b.setStatus(RideStatus.DRIVER_ASSIGNED);
        b.setAssignedAt(Instant.now());
        if (b.getAcceptedAt() == null) {
            b.setAcceptedAt(Instant.now());
        }
        b.setRequestExpiresAt(null);
        bookingRepository.save(b);
        notifyGuest(b, NotificationType.BOOKING_CONFIRMED, "Driver assigned",
                driver.getName() + " (" + vehicle.getName() + ") has been assigned to your ride.");
        return toResponse(b);
    }

    @Transactional
    public TaxiBookingResponse markArriving(Partner partner, UUID bookingId) {
        TaxiBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != RideStatus.DRIVER_ASSIGNED) {
            throw new BookingException("Assign a driver before marking arriving", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(RideStatus.DRIVER_ARRIVING);
        b.setArrivingAt(Instant.now());
        bookingRepository.save(b);
        notifyGuest(b, NotificationType.SYSTEM, "Driver arriving", "Your driver is on the way to the pickup point.");
        return toResponse(b);
    }

    @Transactional
    public TaxiBookingResponse startRide(Partner partner, UUID bookingId) {
        TaxiBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != RideStatus.DRIVER_ASSIGNED && b.getStatus() != RideStatus.DRIVER_ARRIVING) {
            throw new BookingException("Only an assigned ride can be started", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(RideStatus.RIDE_STARTED);
        b.setStartedAt(Instant.now());
        bookingRepository.save(b);
        notifyGuest(b, NotificationType.SYSTEM, "Ride started", "Your ride has started. Have a safe trip!");
        return toResponse(b);
    }

    @Transactional
    public TaxiBookingResponse completeRide(Partner partner, UUID bookingId) {
        TaxiBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != RideStatus.RIDE_STARTED) {
            throw new BookingException("Only an in-progress ride can be completed", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(RideStatus.RIDE_COMPLETED);
        b.setCompletedAt(Instant.now());
        bookingRepository.save(b);
        notifyGuest(b, NotificationType.SYSTEM, "Ride completed", "Your ride is complete. Thanks for riding with us!");
        return toResponse(b);
    }

    @Transactional
    public TaxiBookingResponse cancelByGuest(UUID userId, UUID bookingId, String reason) {
        TaxiBooking existing = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Ride not found", HttpStatus.NOT_FOUND));
        if (!existing.getUserId().equals(userId)) {
            throw new BookingException("Not your ride", HttpStatus.FORBIDDEN);
        }
        CancellationResult result = cancellationRefundService.getObject()
                .cancelAsGuest(PlatformEntityType.TAXI, bookingId, userId, reason);
        TaxiBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Ride not found", HttpStatus.NOT_FOUND));
        if (!result.isAlreadyCancelled()) {
            notificationService.notify(operatorUserId(b), NotificationType.BOOKING_CANCELLED,
                    "Ride cancelled", "A guest cancelled their ride" + (reason == null ? "." : ": " + reason), b.getId());
        }
        return withRefund(toResponse(b), result);
    }

    @Transactional
    public TaxiBookingResponse cancelByPartner(Partner partner, UUID bookingId, String reason) {
        requirePartnerBooking(partner, bookingId);
        CancellationResult result = cancellationRefundService.getObject()
                .cancelAsPartner(PlatformEntityType.TAXI, bookingId, partner.getUserId(), reason);
        TaxiBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Ride not found", HttpStatus.NOT_FOUND));
        return withRefund(toResponse(b), result);
    }

    @Transactional
    public int expireStaleRequests() {
        List<TaxiBooking> stale = bookingRepository
                .findByStatusAndRequestExpiresAtBeforeAndDeletedFalse(RideStatus.REQUESTED, Instant.now());
        for (TaxiBooking b : stale) {
            b.setStatus(RideStatus.CANCELLED);
            b.setCancelledAt(Instant.now());
            b.setCancellationReason("Request expired without acceptance");
            bookingRepository.save(b);
            notifyGuest(b, NotificationType.BOOKING_CANCELLED, "Ride request expired",
                    "Your ride request expired without an operator response.");
        }
        return stale.size();
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    public PageResponse<TaxiBookingResponse> myBookings(UUID userId, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, p)
                .map(this::toResponse));
    }

    public PageResponse<TaxiBookingResponse> partnerBookings(Partner partner, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(partner.getId(), p)
                .map(this::toResponse));
    }

    public PageResponse<TaxiBookingResponse> operatorBookings(UUID operatorId, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100));
        return PageResponse.from(bookingRepository.findByOperatorIdAndDeletedFalseOrderByCreatedAtDesc(operatorId, p)
                .map(this::toResponse));
    }

    public TaxiBookingResponse getForUser(UUID userId, UUID bookingId) {
        TaxiBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Ride not found", HttpStatus.NOT_FOUND));
        if (!b.getUserId().equals(userId)) {
            throw new BookingException("Not your ride", HttpStatus.FORBIDDEN);
        }
        return toResponse(b);
    }

    public TaxiBookingResponse getForPartner(Partner partner, UUID bookingId) {
        return toResponse(requirePartnerBooking(partner, bookingId));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private TaxiOperator requireBookableOperator(UUID operatorId) {
        TaxiOperator operator = operatorRepository.findByIdAndDeletedFalse(operatorId)
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));
        if (operator.getStatus() != PropertyStatus.APPROVED) {
            throw new BookingException("Operator is not open for bookings", HttpStatus.CONFLICT);
        }
        return operator;
    }

    private Instant resolveScheduledAt(TaxiBookingRequest req) {
        if (req.isScheduleNow() || req.getScheduledAt() == null) {
            return Instant.now();
        }
        return req.getScheduledAt();
    }

    private Instant requestExpiry(TaxiBookingRequest req) {
        boolean now = req.isScheduleNow() || req.getScheduledAt() == null;
        return now ? Instant.now().plusSeconds(props.getTaxi().getRequestExpiryMinutes() * 60L) : null;
    }

    /** Reject the assignment if the vehicle or driver is already committed to an overlapping ride. */
    private void ensureNoConflict(TaxiBooking ride, UUID vehicleId, UUID driverId) {
        for (TaxiBooking other : bookingRepository.findByVehicleIdAndDeletedFalseAndStatusIn(vehicleId, OCCUPYING)) {
            if (!other.getId().equals(ride.getId()) && overlaps(ride, other)) {
                throw new BookingException("Vehicle is already assigned to an overlapping ride", HttpStatus.CONFLICT);
            }
        }
        for (TaxiBooking other : bookingRepository.findByDriverIdAndDeletedFalseAndStatusIn(driverId, OCCUPYING)) {
            if (!other.getId().equals(ride.getId()) && overlaps(ride, other)) {
                throw new BookingException("Driver is already assigned to an overlapping ride", HttpStatus.CONFLICT);
            }
        }
    }

    private boolean overlaps(TaxiBooking a, TaxiBooking b) {
        return windowStart(a).isBefore(windowEnd(b)) && windowStart(b).isBefore(windowEnd(a));
    }

    private Instant windowStart(TaxiBooking b) {
        return b.getScheduledAt();
    }

    private Instant windowEnd(TaxiBooking b) {
        int duration = b.getEstimatedDurationMinutes() == null
                ? props.getTaxi().getDefaultRideMinutes() : b.getEstimatedDurationMinutes();
        long minutes = duration + props.getTaxi().getAssignmentBufferMinutes();
        return b.getScheduledAt().plusSeconds(minutes * 60L);
    }

    @Transactional
    public boolean cancelInventoryOnly(UUID bookingId, String reason) {
        TaxiBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Ride not found", HttpStatus.NOT_FOUND));
        if (b.getStatus() == RideStatus.CANCELLED || b.getStatus() == RideStatus.REFUNDED) {
            return false;
        }
        if (!b.getStatus().isCancellable()) {
            throw new BookingException("Ride can no longer be cancelled", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(RideStatus.CANCELLED);
        b.setCancelledAt(Instant.now());
        b.setCancellationReason(reason);
        b.setRequestExpiresAt(null);
        bookingRepository.save(b);
        return true;
    }

    @Transactional
    public void markRefunded(UUID bookingId) {
        TaxiBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Ride not found", HttpStatus.NOT_FOUND));
        if (b.getStatus() == RideStatus.REFUNDED) {
            return;
        }
        b.setStatus(RideStatus.REFUNDED);
        bookingRepository.save(b);
    }

    private TaxiBooking requirePartnerBooking(Partner partner, UUID bookingId) {
        TaxiBooking b = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Ride not found", HttpStatus.NOT_FOUND));
        if (!b.getPartnerId().equals(partner.getId())) {
            throw new BookingException("This ride belongs to another operator", HttpStatus.FORBIDDEN);
        }
        return b;
    }

    private void notifyGuest(TaxiBooking b, NotificationType type, String title, String body) {
        notificationService.notify(b.getUserId(), type, title, body, b.getId());
    }

    private UUID operatorUserId(TaxiBooking b) {
        return operatorRepository.findByIdAndDeletedFalse(b.getOperatorId())
                .map(o -> o.getPartner().getUserId()).orElse(b.getPartnerId());
    }

    private TaxiBookingResponse toResponse(TaxiBooking b) {
        String operatorName = operatorRepository.findById(b.getOperatorId())
                .map(TaxiOperator::getName).orElse(null);
        Vehicle vehicle = b.getVehicleId() == null ? null
                : vehicleRepository.findById(b.getVehicleId()).orElse(null);
        Driver driver = b.getDriverId() == null ? null
                : driverRepository.findById(b.getDriverId()).orElse(null);
        return mapper.toBooking(b, operatorName, vehicle, driver);
    }

    private TaxiBookingResponse withRefund(TaxiBookingResponse response, CancellationResult result) {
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
