package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.BikeFareQuoteRequest;
import com.explorenext.booking.dto.response.BikeFareQuoteResponse;
import com.explorenext.booking.entity.Bike;
import com.explorenext.booking.entity.BikeRentalOperator;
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
public class BikeFareService {
    private final RentalFareBuilder fareBuilder;
    private final RentalCalendar calendar;
    private final FareEngine fareEngine;
    private final CouponRepository couponRepository;
    private final BikeMapper mapper;

    public record FareComputation(RentalFareBuilder.RentalFareResult rental, FareBreakdownResponse fare) {}

    public FareComputation compute(Bike bike, RentalType type, RentalPeriod period, String couponCode) {
        BikeRentalOperator op = bike.getOperator();
        RentalFareBuilder.RentalRateCard rates = rateCard(op, bike);
        ZoneId zone = ZoneId.systemDefault();
        boolean weekend = calendar.periodTouchesWeekend(period, zone);

        RentalFareBuilder.RentalFareInput preInput = new RentalFareBuilder.RentalFareInput(
                type, period, rates, weekend, BigDecimal.ZERO, null, 0, op.getExtraKmRate());
        RentalFareBuilder.RentalFareResult pre = fareBuilder.build(preInput);
        BigDecimal couponAmt = resolveCoupon(couponCode, pre.fareQuote().getBaseFare(), period.pickupAt());

        RentalFareBuilder.RentalFareInput finalInput = new RentalFareBuilder.RentalFareInput(
                type, period, rates, weekend, couponAmt, couponAmt.signum() > 0 ? couponCode : null, 0, op.getExtraKmRate());
        RentalFareBuilder.RentalFareResult result = fareBuilder.build(finalInput);
        FareBreakdownResponse fare = fareEngine.calculate(result.fareQuote());
        return new FareComputation(result, fare);
    }

    public BikeFareQuoteResponse toResponse(FareComputation c, RentalType type) {
        var r = c.rental();
        return mapper.toFareQuote(c.fare(), type, r.baseRental(), r.weekendSurcharge(), r.seasonalSurcharge(),
                r.extraKmCharge(), r.deposit().getComputedAmount());
    }

    public BikeFareQuoteResponse quote(BikeFareQuoteRequest req, Bike bike) {
        RentalPeriod period = new RentalPeriod(req.getPickupAt(), req.getReturnAt());
        return toResponse(compute(bike, req.getRentalType(), period, req.getCouponCode()), req.getRentalType());
    }

    private RentalFareBuilder.RentalRateCard rateCard(BikeRentalOperator op, Bike bike) {
        return RentalFareBuilder.RentalRateCard.builder()
                .currency(op.getCurrency())
                .hourlyRate(coalesce(bike.getHourlyRate(), op.getHourlyRate()))
                .halfDayRate(coalesce(bike.getHalfDayRate(), op.getHalfDayRate()))
                .fullDayRate(coalesce(bike.getFullDayRate(), op.getFullDayRate()))
                .weeklyRate(coalesce(bike.getWeeklyRate(), op.getWeeklyRate()))
                .monthlyRate(coalesce(bike.getMonthlyRate(), op.getMonthlyRate()))
                .weekendSurchargePercent(op.getWeekendSurchargePercent())
                .seasonalMultiplier(op.getSeasonalMultiplier())
                .platformFeePercent(op.getPlatformFeePercent())
                .gstPercent(op.getGstPercent())
                .depositFlat(op.getDepositAmount())
                .depositPercent(op.getDepositPercent())
                .lateFeePerHour(op.getLateFeePerHour())
                .build();
    }

    private BigDecimal coalesce(BigDecimal bike, BigDecimal op) {
        return bike != null && bike.signum() > 0 ? bike : (op == null ? BigDecimal.ZERO : op);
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
