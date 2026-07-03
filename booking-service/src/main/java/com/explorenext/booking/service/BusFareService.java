package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.SeatSelectionRequest;
import com.explorenext.booking.dto.response.BusFareQuoteResponse;
import com.explorenext.booking.dto.response.SeatFareLineResponse;
import com.explorenext.booking.entity.BusOperator;
import com.explorenext.booking.entity.BusRoute;
import com.explorenext.booking.entity.BusTrip;
import com.explorenext.booking.entity.Coupon;
import com.explorenext.booking.enums.SeatClass;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.CouponRepository;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import com.explorenext.booking.transport.fare.FareEngine;
import com.explorenext.booking.transport.fare.FareQuote;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BusFareService {
    private final FareEngine fareEngine;
    private final CouponRepository couponRepository;
    private final BusMapper mapper;

    public record FareComputation(BigDecimal seatBase, BigDecimal distanceFare, BigDecimal seatClassSurcharge,
                                  BigDecimal weekendSurcharge, BigDecimal seasonalSurcharge,
                                  FareBreakdownResponse fare, List<SeatFareLineResponse> lines) {}

    public FareComputation compute(BusTrip trip, List<SeatSelectionRequest> seats, String couponCode) {
        BusOperator op = trip.getOperator();
        BusRoute route = trip.getRoute();
        int seatCount = seats.size();

        List<SeatFareLineResponse> lines = new ArrayList<>();
        BigDecimal seatBase = BigDecimal.ZERO;
        BigDecimal classSurcharge = BigDecimal.ZERO;
        for (SeatSelectionRequest s : seats) {
            BigDecimal seatFare = fareForSeat(trip, s.getSeatClass());
            BigDecimal base = trip.getBaseFare() != null ? trip.getBaseFare() : op.getBaseFare();
            BigDecimal line = base.add(seatFare);
            seatBase = seatBase.add(base);
            classSurcharge = classSurcharge.add(seatFare);
            lines.add(SeatFareLineResponse.builder().seatNumber(s.getSeatNumber()).amount(line).build());
        }

        BigDecimal distanceFare = route.getDistanceKm().multiply(op.getPerKmRate())
                .multiply(BigDecimal.valueOf(seatCount)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal preSurcharge = seatBase.add(classSurcharge).add(distanceFare);

        boolean weekend = isWeekend(trip.getDepartureAt());
        BigDecimal weekendCharge = weekend
                ? preSurcharge.multiply(op.getWeekendSurchargePercent()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal seasonalMult = op.getSeasonalMultiplier() == null ? BigDecimal.ONE : op.getSeasonalMultiplier();
        BigDecimal seasonalCharge = seasonalMult.compareTo(BigDecimal.ONE) > 0
                ? preSurcharge.multiply(seasonalMult.subtract(BigDecimal.ONE)).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal packedBase = preSurcharge.add(weekendCharge).add(seasonalCharge);

        FareQuote preQuote = FareQuote.builder()
                .currency(op.getCurrency())
                .baseFare(packedBase)
                .platformFeePercent(op.getPlatformFeePercent())
                .gstPercent(op.getGstPercent())
                .build();
        FareBreakdownResponse pre = fareEngine.calculate(preQuote);
        BigDecimal couponAmount = resolveCoupon(couponCode, pre.getFareSubtotal(), trip.getDepartureAt());

        FareQuote finalQuote = FareQuote.builder()
                .currency(op.getCurrency())
                .baseFare(packedBase)
                .couponCode(couponAmount.signum() > 0 ? couponCode : null)
                .couponAmount(couponAmount)
                .platformFeePercent(op.getPlatformFeePercent())
                .gstPercent(op.getGstPercent())
                .build();
        FareBreakdownResponse fare = fareEngine.calculate(finalQuote);

        return new FareComputation(seatBase, distanceFare, classSurcharge, weekendCharge, seasonalCharge, fare, lines);
    }

    public BusFareQuoteResponse toResponse(FareComputation c) {
        return mapper.toFareQuote(c.fare(), c.seatBase(), c.distanceFare(), c.seatClassSurcharge(),
                c.weekendSurcharge(), c.seasonalSurcharge(), c.lines());
    }

    private BigDecimal fareForSeat(BusTrip trip, SeatClass seatClass) {
        if (seatClass == null) seatClass = SeatClass.SEATER;
        return switch (seatClass) {
            case SLEEPER -> nz(trip.getSleeperFare());
            case SEATER -> nz(trip.getSeaterFare());
            case SEMI_SLEEPER -> nz(trip.getSleeperFare()).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
            case LUXURY -> nz(trip.getBaseFare()).multiply(new BigDecimal("1.5")).setScale(2, RoundingMode.HALF_UP);
        };
    }

    private boolean isWeekend(Instant departure) {
        DayOfWeek dow = departure.atZone(ZoneId.systemDefault()).getDayOfWeek();
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
    }

    private BigDecimal resolveCoupon(String code, BigDecimal subtotal, Instant departure) {
        if (code == null || code.isBlank() || subtotal == null || subtotal.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        Coupon coupon = couponRepository.findByCodeIgnoreCaseAndActiveTrueAndDeletedFalse(code.trim())
                .orElseThrow(() -> new BookingException("Invalid or expired coupon", HttpStatus.BAD_REQUEST));
        LocalDate reference = departure == null ? LocalDate.now() : LocalDate.ofInstant(departure, ZoneId.systemDefault());
        if (coupon.getValidFrom() != null && reference.isBefore(coupon.getValidFrom())) {
            throw new BookingException("Coupon not yet valid", HttpStatus.BAD_REQUEST);
        }
        if (coupon.getValidUntil() != null && reference.isAfter(coupon.getValidUntil())) {
            throw new BookingException("Coupon has expired", HttpStatus.BAD_REQUEST);
        }
        if (coupon.getMinSubtotal() != null && subtotal.compareTo(coupon.getMinSubtotal()) < 0) {
            throw new BookingException("Order does not meet the coupon minimum", HttpStatus.BAD_REQUEST);
        }
        BigDecimal discount;
        if (coupon.getPercentOff() != null && coupon.getPercentOff().signum() > 0) {
            discount = subtotal.multiply(coupon.getPercentOff()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            if (coupon.getMaxDiscount() != null && discount.compareTo(coupon.getMaxDiscount()) > 0) {
                discount = coupon.getMaxDiscount();
            }
        } else if (coupon.getFlatOff() != null) {
            discount = coupon.getFlatOff();
        } else {
            discount = BigDecimal.ZERO;
        }
        return discount.min(subtotal).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
