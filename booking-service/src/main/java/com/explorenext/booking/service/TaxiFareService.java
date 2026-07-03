package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.entity.Coupon;
import com.explorenext.booking.entity.TaxiOperator;
import com.explorenext.booking.entity.Vehicle;
import com.explorenext.booking.enums.RideServiceType;
import com.explorenext.booking.enums.VehicleCategory;
import com.explorenext.booking.enums.VehicleStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.CouponRepository;
import com.explorenext.booking.repository.VehicleRepository;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import com.explorenext.booking.transport.fare.FareEngine;
import com.explorenext.booking.transport.fare.FareQuote;
import com.explorenext.booking.transport.route.RouteEstimate;
import com.explorenext.booking.transport.route.RouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Bridges a taxi operator + vehicle's pricing config with the reusable {@link FareEngine}.
 * Resolves the route (distance/time), detects night rides, applies coupons against the fare
 * subtotal, and produces the final breakdown. The same code path prices an estimate and a booking.
 */
@Service
@RequiredArgsConstructor
public class TaxiFareService {
    private static final double AVG_SPEED_KMH = 30.0;

    private final AppProperties props;
    private final RouteService routeService;
    private final CouponRepository couponRepository;
    private final VehicleRepository vehicleRepository;
    private final FareEngine fareEngine;

    /** Resolved route + night flag + full fare breakdown for a trip. */
    public record FareComputation(RouteEstimate route, boolean nightRide, FareBreakdownResponse fare) {}

    /**
     * Resolve the vehicle to price: an explicit vehicle id (must be bookable) or the
     * cheapest active+visible vehicle of the requested category.
     */
    public Vehicle resolveVehicle(TaxiOperator operator, UUID vehicleId, VehicleCategory category) {
        if (vehicleId != null) {
            Vehicle v = vehicleRepository.findByIdAndDeletedFalse(vehicleId)
                    .orElseThrow(() -> new BookingException("Vehicle not found", HttpStatus.NOT_FOUND));
            if (!v.getOperator().getId().equals(operator.getId())) {
                throw new BookingException("Vehicle does not belong to this operator", HttpStatus.BAD_REQUEST);
            }
            return v;
        }
        List<Vehicle> active = vehicleRepository
                .findByOperator_IdAndDeletedFalseAndStatusAndVisibleTrue(operator.getId(), VehicleStatus.ACTIVE);
        return active.stream()
                .filter(v -> category == null || v.getCategory() == category)
                .min(Comparator.comparing(Vehicle::getPerKmRate))
                .orElseThrow(() -> new BookingException(
                        category == null ? "This operator has no bookable vehicles"
                                : "No bookable " + category + " vehicle available",
                        HttpStatus.CONFLICT));
    }

    public FareComputation compute(TaxiOperator op, Vehicle vehicle, RideServiceType serviceType,
                                   Double pickupLat, Double pickupLng, Double destLat, Double destLng,
                                   BigDecimal distanceOverride, Instant scheduledAt, Integer rentalHours,
                                   Integer waitingMinutes, BigDecimal tollAmount, String couponCode) {
        RouteEstimate route = resolveRoute(serviceType, pickupLat, pickupLng, destLat, destLng,
                distanceOverride, rentalHours);
        boolean nightRide = isNightRide(op, scheduledAt == null ? Instant.now() : scheduledAt);

        // 1st pass to obtain the fare subtotal the coupon applies to.
        FareQuote base = buildQuote(op, vehicle, serviceType, route, nightRide, waitingMinutes, tollAmount,
                null, BigDecimal.ZERO);
        FareBreakdownResponse pre = fareEngine.calculate(base);

        BigDecimal couponAmount = resolveCoupon(couponCode, pre.getFareSubtotal(), scheduledAt);

        FareQuote finalQuote = buildQuote(op, vehicle, serviceType, route, nightRide, waitingMinutes, tollAmount,
                couponCode, couponAmount);
        FareBreakdownResponse fare = fareEngine.calculate(finalQuote);
        return new FareComputation(route, nightRide, fare);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private FareQuote buildQuote(TaxiOperator op, Vehicle v, RideServiceType serviceType, RouteEstimate route,
                                 boolean nightRide, Integer waitingMinutes, BigDecimal tollAmount,
                                 String couponCode, BigDecimal couponAmount) {
        return FareQuote.builder()
                .currency(op.getCurrency())
                .baseFare(v.getBaseFare())
                .distanceKm(route.distanceKm())
                .perKmRate(v.getPerKmRate())
                .durationMinutes(route.durationMinutes())
                .perMinuteRate(v.getPerMinuteRate())
                .surgeMultiplier(op.getSurgeMultiplier())
                .nightRide(nightRide)
                .nightSurchargePercent(op.getNightSurchargePercent())
                .airportRide(serviceType.isAirport())
                .airportSurcharge(op.getAirportSurcharge())
                .waitingMinutes(waitingMinutes == null ? 0 : Math.max(0, waitingMinutes))
                .waitingChargePerMinute(op.getWaitingChargePerMinute())
                .tollAmount(tollAmount)
                .minimumFare(op.getMinimumFare())
                .couponCode(couponCode)
                .couponAmount(couponAmount)
                .platformFeePercent(props.getTaxi().getPlatformFeePercent())
                .gstPercent(props.getTaxi().getGstPercent())
                .build();
    }

    private RouteEstimate resolveRoute(RideServiceType serviceType, Double pLat, Double pLng,
                                       Double dLat, Double dLng, BigDecimal distanceOverride, Integer rentalHours) {
        if (distanceOverride != null && distanceOverride.signum() > 0) {
            int minutes = (int) Math.max(1, Math.round(distanceOverride.doubleValue() / AVG_SPEED_KMH * 60.0));
            return new RouteEstimate(distanceOverride.setScale(2, RoundingMode.HALF_UP), minutes, "manual");
        }
        if (serviceType == RideServiceType.HOURLY_RENTAL) {
            int minutes = rentalHours == null ? props.getTaxi().getDefaultRideMinutes() : Math.max(1, rentalHours) * 60;
            return new RouteEstimate(BigDecimal.ZERO, minutes, "hourly");
        }
        if (pLat != null && pLng != null && dLat != null && dLng != null) {
            return routeService.estimate(pLat, pLng, dLat, dLng);
        }
        return new RouteEstimate(BigDecimal.ZERO, 0, "none");
    }

    private boolean isNightRide(TaxiOperator op, Instant when) {
        if (op.getNightSurchargePercent() == null || op.getNightSurchargePercent().signum() <= 0) {
            return false;
        }
        int hour = LocalTime.ofInstant(when, ZoneId.systemDefault()).getHour();
        int start = op.getNightStartHour();
        int end = op.getNightEndHour();
        if (start == end) {
            return false;
        }
        return start < end ? (hour >= start && hour < end) : (hour >= start || hour < end);
    }

    private BigDecimal resolveCoupon(String code, BigDecimal base, Instant scheduledAt) {
        if (code == null || code.isBlank() || base == null || base.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        Coupon coupon = couponRepository.findByCodeIgnoreCaseAndActiveTrueAndDeletedFalse(code.trim())
                .orElseThrow(() -> new BookingException("Invalid or expired coupon", HttpStatus.BAD_REQUEST));
        LocalDate reference = scheduledAt == null
                ? LocalDate.now() : LocalDate.ofInstant(scheduledAt, ZoneId.systemDefault());
        if (coupon.getValidFrom() != null && reference.isBefore(coupon.getValidFrom())) {
            throw new BookingException("Coupon not yet valid", HttpStatus.BAD_REQUEST);
        }
        if (coupon.getValidUntil() != null && reference.isAfter(coupon.getValidUntil())) {
            throw new BookingException("Coupon has expired", HttpStatus.BAD_REQUEST);
        }
        if (coupon.getMinSubtotal() != null && base.compareTo(coupon.getMinSubtotal()) < 0) {
            throw new BookingException("Order does not meet the coupon minimum", HttpStatus.BAD_REQUEST);
        }
        BigDecimal amount;
        if (coupon.getPercentOff() != null && coupon.getPercentOff().signum() > 0) {
            amount = base.multiply(coupon.getPercentOff()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            if (coupon.getMaxDiscount() != null && amount.compareTo(coupon.getMaxDiscount()) > 0) {
                amount = coupon.getMaxDiscount();
            }
        } else if (coupon.getFlatOff() != null) {
            amount = coupon.getFlatOff();
        } else {
            amount = BigDecimal.ZERO;
        }
        return amount.min(base).setScale(2, RoundingMode.HALF_UP);
    }
}
