package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.CarFareQuoteRequest;
import com.explorenext.booking.dto.response.CarFareQuoteResponse;
import com.explorenext.booking.entity.Car;
import com.explorenext.booking.entity.CarRentalOperator;
import com.explorenext.booking.entity.Coupon;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.CouponRepository;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import com.explorenext.booking.transport.fare.FareEngine;
import com.explorenext.booking.transport.rental.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;

@Service
@RequiredArgsConstructor
public class CarFareService {
    private final RentalFareBuilder fareBuilder;
    private final RentalCalendar calendar;
    private final FareEngine fareEngine;
    private final CouponRepository couponRepository;
    private final CarMapper mapper;

    public record FareOptions(boolean airportPickup, boolean airportReturn, boolean includeInsurance) {}
    public record FareComputation(RentalFareBuilder.RentalFareResult rental, FareBreakdownResponse fare) {}

    public FareComputation compute(Car car, RentalType type, RentalPeriod period, String couponCode, FareOptions opts) {
        CarRentalOperator op = car.getOperator();
        RentalFareBuilder.RentalRateCard rates = rateCard(op, car);
        RentalSurcharges surcharges = buildSurcharges(op, opts);
        ZoneId zone = ZoneId.systemDefault();
        boolean weekend = calendar.periodTouchesWeekend(period, zone);

        RentalFareBuilder.RentalFareInput preInput = new RentalFareBuilder.RentalFareInput(
                type, period, rates, weekend, BigDecimal.ZERO, null, 0, op.getExtraKmRate(), surcharges);
        RentalFareBuilder.RentalFareResult pre = fareBuilder.build(preInput);
        BigDecimal couponAmt = resolveCoupon(couponCode, pre.fareQuote().getBaseFare(), period.pickupAt());

        RentalFareBuilder.RentalFareInput finalInput = new RentalFareBuilder.RentalFareInput(
                type, period, rates, weekend, couponAmt, couponAmt.signum() > 0 ? couponCode : null,
                0, op.getExtraKmRate(), surcharges);
        RentalFareBuilder.RentalFareResult result = fareBuilder.build(finalInput);
        FareBreakdownResponse fare = fareEngine.calculate(result.fareQuote());
        return new FareComputation(result, fare);
    }

    public CarFareQuoteResponse toResponse(FareComputation c, RentalType type) {
        var r = c.rental();
        var s = r.surcharges();
        BigDecimal airport = nz(s.airportPickup()).add(nz(s.airportReturn()));
        return mapper.toFareQuote(c.fare(), type, r.baseRental(), r.weekendSurcharge(), r.seasonalSurcharge(),
                airport, nz(s.insurance()), r.extraKmCharge(), r.deposit().getComputedAmount());
    }

    public CarFareQuoteResponse quote(CarFareQuoteRequest req, Car car) {
        RentalPeriod period = new RentalPeriod(req.getPickupAt(), req.getReturnAt());
        FareOptions opts = new FareOptions(
                Boolean.TRUE.equals(req.getAirportPickup()),
                Boolean.TRUE.equals(req.getAirportReturn()),
                Boolean.TRUE.equals(req.getIncludeInsurance()));
        return toResponse(compute(car, req.getRentalType(), period, req.getCouponCode(), opts), req.getRentalType());
    }

    public FareOptions optionsFrom(CarFareQuoteRequest req) {
        return new FareOptions(Boolean.TRUE.equals(req.getAirportPickup()),
                Boolean.TRUE.equals(req.getAirportReturn()), Boolean.TRUE.equals(req.getIncludeInsurance()));
    }

    public FareOptions optionsFrom(com.explorenext.booking.dto.request.CarBookingRequest req) {
        return new FareOptions(Boolean.TRUE.equals(req.getAirportPickup()),
                Boolean.TRUE.equals(req.getAirportReturn()), Boolean.TRUE.equals(req.getIncludeInsurance()));
    }

    private RentalSurcharges buildSurcharges(CarRentalOperator op, FareOptions opts) {
        return RentalSurcharges.builder()
                .airportPickup(opts.airportPickup() ? op.getAirportPickupSurcharge() : BigDecimal.ZERO)
                .airportReturn(opts.airportReturn() ? op.getAirportReturnSurcharge() : BigDecimal.ZERO)
                .insurance(opts.includeInsurance() ? op.getInsuranceFeeFlat() : BigDecimal.ZERO)
                .build();
    }

    private RentalFareBuilder.RentalRateCard rateCard(CarRentalOperator op, Car car) {
        return RentalFareBuilder.RentalRateCard.builder()
                .currency(op.getCurrency())
                .hourlyRate(coalesce(car.getHourlyRate(), op.getHourlyRate()))
                .halfDayRate(BigDecimal.ZERO)
                .fullDayRate(coalesce(car.getDailyRate(), op.getDailyRate()))
                .weeklyRate(coalesce(car.getWeeklyRate(), op.getWeeklyRate()))
                .monthlyRate(coalesce(car.getMonthlyRate(), op.getMonthlyRate()))
                .weekendSurchargePercent(op.getWeekendSurchargePercent())
                .seasonalMultiplier(op.getSeasonalMultiplier())
                .platformFeePercent(op.getPlatformFeePercent())
                .gstPercent(op.getGstPercent())
                .depositFlat(op.getDepositAmount())
                .depositPercent(op.getDepositPercent())
                .lateFeePerHour(op.getLateFeePerHour())
                .build();
    }

    private BigDecimal coalesce(BigDecimal car, BigDecimal op) {
        return car != null && car.signum() > 0 ? car : (op == null ? BigDecimal.ZERO : op);
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private BigDecimal resolveCoupon(String code, BigDecimal base, Instant pickup) {
        if (code == null || code.isBlank()) return BigDecimal.ZERO;
        Coupon coupon = couponRepository.findByCodeIgnoreCaseAndActiveTrueAndDeletedFalse(code.trim())
                .orElseThrow(() -> new BookingException("Invalid coupon", HttpStatus.BAD_REQUEST));
        LocalDate ref = LocalDate.ofInstant(pickup, ZoneId.systemDefault());
        if (coupon.getValidFrom() != null && ref.isBefore(coupon.getValidFrom()))
            throw new BookingException("Coupon not yet valid", HttpStatus.BAD_REQUEST);
        if (coupon.getValidUntil() != null && ref.isAfter(coupon.getValidUntil()))
            throw new BookingException("Coupon expired", HttpStatus.BAD_REQUEST);
        BigDecimal amt = coupon.getPercentOff() != null && coupon.getPercentOff().signum() > 0
                ? base.multiply(coupon.getPercentOff()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : (coupon.getFlatOff() == null ? BigDecimal.ZERO : coupon.getFlatOff());
        return amt.min(base);
    }
}
