package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.CarBookingStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.finance.checkout.BookingCheckoutService;
import com.explorenext.booking.idempotency.BookingIdempotencyService;
import com.explorenext.booking.platform.dto.CancellationResult;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.CancellationRefundService;
import com.explorenext.booking.repository.CarBookingRepository;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import com.explorenext.booking.transport.rental.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CarBookingService {
    private final CarBookingRepository bookingRepository;
    private final CarFleetService fleetService;
    private final CarFareService fareService;
    private final CarMapper mapper;
    private final RentalAvailability availability;
    private final RentalFareBuilder fareBuilder;
    private final BookingCheckoutService bookingCheckoutService;
    private final BookingIdempotencyService bookingIdempotencyService;
    private final ObjectProvider<CancellationRefundService> cancellationRefundService;

    public CarFareQuoteResponse quote(CarFareQuoteRequest req) {
        Car car = fleetService.requireRentableCar(req.getCarId());
        return fareService.quote(req, car);
    }

    @Transactional
    public CarBookingResponse book(CarBookingRequest req) {
        UUID userId = SecurityUtils.currentUserId();
        String idempotencyKey = bookingIdempotencyService.requireKey(req.getIdempotencyKey());
        String fingerprint = BookingIdempotencyService.fingerprint(
                req.getCarId(), req.getRentalType(), req.getPickupAt(), req.getReturnAt(),
                req.getPickupLocation(), req.getDropoffLocation(),
                req.getAirportPickup(), req.getAirportReturn(), req.getIncludeInsurance(),
                req.getCouponCode());
        var replayId = bookingIdempotencyService.findReplayBookingId(
                userId, BookingIdempotencyService.OP_CAR_CREATE, idempotencyKey, fingerprint);
        if (replayId.isPresent()) {
            return responseWithCheckout(replayId.get(), userId);
        }

        Car car = fleetService.requireRentableCar(req.getCarId());
        RentalPeriod period = new RentalPeriod(req.getPickupAt(), req.getReturnAt());
        assertAvailable(car, period, null);

        CarFareService.FareOptions opts = fareService.optionsFrom(req);
        var fare = fareService.compute(car, req.getRentalType(), period, req.getCouponCode(), opts);
        FareBreakdownResponse f = fare.fare();
        var rental = fare.rental();
        var surcharges = rental.surcharges();
        BigDecimal airportSurcharge = nz(surcharges.airportPickup()).add(nz(surcharges.airportReturn()));
        BigDecimal insuranceAmount = nz(surcharges.insurance());

        CarBooking booking = CarBooking.builder()
                .userId(userId).car(car).operator(car.getOperator()).partnerId(car.getOperator().getPartner().getId())
                .rentalType(req.getRentalType()).status(CarBookingStatus.REQUESTED)
                .pickupLocation(req.getPickupLocation()).dropoffLocation(req.getDropoffLocation())
                .airportPickup(Boolean.TRUE.equals(req.getAirportPickup()))
                .airportReturn(Boolean.TRUE.equals(req.getAirportReturn()))
                .pickupAt(req.getPickupAt()).returnAt(req.getReturnAt())
                .currency(f.getCurrency())
                .baseRental(rental.baseRental()).weekendSurcharge(rental.weekendSurcharge())
                .seasonalSurcharge(rental.seasonalSurcharge())
                .airportSurcharge(airportSurcharge).insuranceAmount(insuranceAmount)
                .extraKmCharge(rental.extraKmCharge())
                .fareSubtotal(f.getFareSubtotal()).couponCode(f.getCouponCode()).couponAmount(f.getCouponAmount())
                .platformFee(f.getPlatformFee()).taxAmount(f.getTaxAmount())
                .depositAmount(rental.deposit().getComputedAmount())
                .totalAmount(f.getTotal().add(rental.deposit().getComputedAmount()))
                .guestName(req.getGuestName()).guestPhone(req.getGuestPhone()).notes(req.getNotes())
                .confirmedAt(null)
                .build();
        booking = bookingRepository.save(booking);

        UUID winnerId = bookingIdempotencyService.recordOrReplay(
                userId, BookingIdempotencyService.OP_CAR_CREATE, idempotencyKey,
                fingerprint, PlatformEntityType.CAR, booking.getId());
        if (!winnerId.equals(booking.getId())) {
            booking.setDeleted(true);
            booking.setDeletedAt(Instant.now());
            bookingRepository.save(booking);
            return responseWithCheckout(winnerId, userId);
        }

        var checkout = bookingCheckoutService.startCheckout(PlatformEntityType.CAR, booking.getId(), userId);
        booking = bookingRepository.findByIdAndDeletedFalse(booking.getId()).orElse(booking);
        return mapper.toBooking(booking).toBuilder().checkout(checkout).build();
    }

    private CarBookingResponse responseWithCheckout(UUID bookingId, UUID userId) {
        CarBooking booking = bookingRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!booking.getUserId().equals(userId)) {
            throw new BookingException("Not authorized for this booking", HttpStatus.FORBIDDEN);
        }
        var checkout = bookingCheckoutService.startCheckout(PlatformEntityType.CAR, bookingId, userId);
        return mapper.toBooking(booking).toBuilder().checkout(checkout).build();
    }

    public PageResponse<CarBookingResponse> myBookings(int page, int size) {
        UUID userId = SecurityUtils.currentUserId();
        Pageable p = PageRequest.of(page, Math.min(size, 50), Sort.by("createdAt").descending());
        return PageResponse.from(bookingRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, p).map(mapper::toBooking));
    }

    @Transactional
    public CarBookingResponse cancel(UUID bookingId, String reason) {
        UUID userId = SecurityUtils.currentUserId();
        CarBooking existing = bookingRepository.findByIdAndUserIdAndDeletedFalse(bookingId, userId)
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        CancellationResult result = cancellationRefundService.getObject()
                .cancelAsGuest(PlatformEntityType.CAR, bookingId, userId, reason);
        CarBooking b = bookingRepository.findById(bookingId).filter(x -> !x.isDeleted()).orElse(existing);
        return withRefund(mapper.toBooking(b), result);
    }

    @Transactional
    public boolean cancelInventoryOnly(UUID bookingId, String reason) {
        CarBooking b = bookingRepository.findById(bookingId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (b.getStatus() == CarBookingStatus.CANCELLED || b.getStatus() == CarBookingStatus.REFUNDED) {
            return false;
        }
        if (!b.getStatus().occupiesCar()) {
            throw new BookingException("Cannot cancel", HttpStatus.BAD_REQUEST);
        }
        if (b.getPickupAt().isBefore(Instant.now())) {
            throw new BookingException("Cannot cancel after pickup time", HttpStatus.BAD_REQUEST);
        }
        b.setStatus(CarBookingStatus.CANCELLED);
        b.setCancelledAt(Instant.now());
        b.setCancellationReason(reason);
        bookingRepository.save(b);
        return true;
    }

    @Transactional
    public void markRefunded(UUID bookingId) {
        CarBooking b = bookingRepository.findById(bookingId)
                .filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (b.getStatus() == CarBookingStatus.REFUNDED) {
            return;
        }
        b.setStatus(CarBookingStatus.REFUNDED);
        bookingRepository.save(b);
    }

    @Transactional
    public CarBookingResponse pickup(Partner partner, UUID bookingId, InspectionRequest insp) {
        CarBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != CarBookingStatus.CONFIRMED)
            throw new BookingException("Only confirmed bookings can be picked up", HttpStatus.BAD_REQUEST);
        b.setStatus(CarBookingStatus.PICKED_UP);
        b.setPickedUpAt(Instant.now());
        if (insp != null) {
            b.setOdometerPickup(insp.getOdometer());
            b.setFuelLevelPickup(insp.getFuelLevel());
            Inspection inspection = Inspection.builder().inspectedAt(Instant.now())
                    .odometer(insp.getOdometer()).fuelLevel(insp.getFuelLevel())
                    .damageNotes(insp.getDamageNotes()).photoUrls(insp.getPhotoUrls())
                    .inspectorNotes(insp.getInspectorNotes()).build();
            b.setPickupInspectionJson(mapper.toJson(inspection));
        }
        return mapper.toBooking(bookingRepository.save(b));
    }

    @Transactional
    public CarBookingResponse completeReturn(Partner partner, UUID bookingId, CarReturnRequest req) {
        CarBooking b = requirePartnerBooking(partner, bookingId);
        if (b.getStatus() != CarBookingStatus.PICKED_UP)
            throw new BookingException("Car must be picked up first", HttpStatus.BAD_REQUEST);
        Instant actualReturn = Instant.now();
        b.setActualReturnAt(actualReturn);
        b.setStatus(CarBookingStatus.RETURNED);
        b.setReturnedAt(actualReturn);

        CarRentalOperator op = b.getOperator();
        LateFee late = fareBuilder.computeLateFee(b.getReturnAt(), actualReturn, op.getLateFeePerHour());
        b.setLateFee(late.getTotal());

        if (req != null && req.getInspection() != null) {
            InspectionRequest insp = req.getInspection();
            b.setOdometerReturn(insp.getOdometer());
            b.setFuelLevelReturn(insp.getFuelLevel());
            Inspection inspection = Inspection.builder().inspectedAt(actualReturn)
                    .odometer(insp.getOdometer()).fuelLevel(insp.getFuelLevel())
                    .damageNotes(insp.getDamageNotes()).photoUrls(insp.getPhotoUrls()).build();
            b.setReturnInspectionJson(mapper.toJson(inspection));
        }
        if (req != null && req.getExtraKm() != null && req.getExtraKm() > 0) {
            b.setExtraKmCharge(op.getExtraKmRate().multiply(BigDecimal.valueOf(req.getExtraKm())));
        }
        if (req != null && req.getDamageFee() != null) b.setDamageFee(req.getDamageFee());
        if (req != null && req.getDamageNotes() != null) b.setDamageNotes(req.getDamageNotes());

        b.setTotalAmount(b.getTotalAmount().add(b.getLateFee()).add(b.getExtraKmCharge()).add(b.getDamageFee()));
        return mapper.toBooking(bookingRepository.save(b));
    }

    public PageResponse<CarBookingResponse> partnerBookings(Partner partner, int page, int size) {
        List<CarBookingResponse> all = bookingRepository.findByPartnerIdAndDeletedFalse(partner.getId()).stream()
                .sorted(Comparator.comparing(CarBooking::getCreatedAt).reversed())
                .map(mapper::toBooking).collect(Collectors.toList());
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return PageResponse.<CarBookingResponse>builder().content(all.subList(from, to))
                .page(page).size(size).totalElements(all.size())
                .totalPages((int) Math.ceil((double) all.size() / Math.max(size, 1))).last(to >= all.size()).build();
    }

    private CarBooking requirePartnerBooking(Partner partner, UUID bookingId) {
        CarBooking b = bookingRepository.findById(bookingId).filter(x -> !x.isDeleted())
                .orElseThrow(() -> new BookingException("Booking not found", HttpStatus.NOT_FOUND));
        if (!b.getPartnerId().equals(partner.getId()))
            throw new BookingException("Forbidden", HttpStatus.FORBIDDEN);
        return b;
    }

    private void assertAvailable(Car car, RentalPeriod period, UUID excludeId) {
        if (availability.isUnderMaintenance(period.pickupAt(), period.returnAt(), car.getMaintenanceUntil()))
            throw new BookingException("Car is under maintenance", HttpStatus.CONFLICT);
        List<CarBookingStatus> active = List.of(CarBookingStatus.REQUESTED, CarBookingStatus.CONFIRMED, CarBookingStatus.PICKED_UP);
        var conflicts = bookingRepository.findConflicts(car.getId(), period.pickupAt(), period.returnAt(), active, excludeId);
        if (!conflicts.isEmpty())
            throw new BookingException("Car is not available for the selected period", HttpStatus.CONFLICT);
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private CarBookingResponse withRefund(CarBookingResponse response, CancellationResult result) {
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
