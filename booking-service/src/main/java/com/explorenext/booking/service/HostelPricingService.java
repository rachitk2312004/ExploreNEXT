package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.response.PriceBreakdownResponse;
import com.explorenext.booking.entity.Coupon;
import com.explorenext.booking.entity.HostelDorm;
import com.explorenext.booking.entity.HostelPrivateRoom;
import com.explorenext.booking.entity.SeasonalPricing;
import com.explorenext.booking.enums.AccommodationUnitType;
import com.explorenext.booking.enums.PricingPeriodType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.CouponRepository;
import com.explorenext.booking.repository.SeasonalPricingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Single source of truth for hostel pricing (dorm beds + private rooms). Reuses
 * the platform fee/GST configuration, seasonal-pricing overrides, coupons, and
 * the shared {@link PriceBreakdownResponse} so the hostel quote/booking amounts
 * always match what the guest is shown.
 */
@Service
@RequiredArgsConstructor
public class HostelPricingService {
    private final AppProperties props;
    private final SeasonalPricingRepository seasonalPricingRepository;
    private final CouponRepository couponRepository;

    public PriceBreakdownResponse quoteBed(HostelDorm dorm, LocalDate checkIn, LocalDate checkOut,
                                           int beds, String couponCode) {
        validateDates(checkIn, checkOut, dorm.getMinStayNights(), dorm.getMaxStayNights());
        if (beds < 1) {
            throw new BookingException("At least one bed is required", HttpStatus.BAD_REQUEST);
        }
        List<SeasonalPricing> overrides = seasonalPricingRepository
                .findByUnitTypeAndUnitIdAndDeletedFalse(AccommodationUnitType.HOSTEL_DORM, dorm.getId());
        return build(checkIn, checkOut, beds, beds, dorm.getCurrency(),
                dorm.getPricePerBed(), dorm.getWeekendPrice(), dorm.getDiscountPercent(),
                overrides, couponCode);
    }

    public PriceBreakdownResponse quotePrivateRoom(HostelPrivateRoom room, LocalDate checkIn, LocalDate checkOut,
                                                   int rooms, int guests, String couponCode) {
        validateDates(checkIn, checkOut, room.getMinStayNights(), room.getMaxStayNights());
        if (rooms < 1) {
            throw new BookingException("At least one room is required", HttpStatus.BAD_REQUEST);
        }
        if (guests > room.getMaxGuests() * rooms) {
            throw new BookingException("Too many guests for " + rooms + " room(s)", HttpStatus.BAD_REQUEST);
        }
        List<SeasonalPricing> overrides = seasonalPricingRepository
                .findByUnitTypeAndUnitIdAndDeletedFalse(AccommodationUnitType.HOSTEL_PRIVATE_ROOM, room.getId());
        return build(checkIn, checkOut, rooms, guests, room.getCurrency(),
                room.getBasePrice(), room.getWeekendPrice(), room.getDiscountPercent(),
                overrides, couponCode);
    }

    public PriceBreakdownResponse.NightlyRate nightlyRateForDorm(HostelDorm dorm, LocalDate date) {
        List<SeasonalPricing> overrides = seasonalPricingRepository
                .findByUnitTypeAndUnitIdAndDeletedFalse(AccommodationUnitType.HOSTEL_DORM, dorm.getId());
        NightRate nr = nightlyRate(date, dorm.getPricePerBed(), dorm.getWeekendPrice(), overrides);
        return PriceBreakdownResponse.NightlyRate.builder().date(date).rate(nr.rate).rateType(nr.type).build();
    }

    public PriceBreakdownResponse.NightlyRate nightlyRateForPrivateRoom(HostelPrivateRoom room, LocalDate date) {
        List<SeasonalPricing> overrides = seasonalPricingRepository
                .findByUnitTypeAndUnitIdAndDeletedFalse(AccommodationUnitType.HOSTEL_PRIVATE_ROOM, room.getId());
        NightRate nr = nightlyRate(date, room.getBasePrice(), room.getWeekendPrice(), overrides);
        return PriceBreakdownResponse.NightlyRate.builder().date(date).rate(nr.rate).rateType(nr.type).build();
    }

    // ── Core ───────────────────────────────────────────────────────────────────

    private PriceBreakdownResponse build(LocalDate checkIn, LocalDate checkOut, int units, int guests,
                                         String currency, BigDecimal baseRate, BigDecimal weekendRate,
                                         BigDecimal discountPct, List<SeasonalPricing> overrides, String couponCode) {
        int nights = (int) (checkOut.toEpochDay() - checkIn.toEpochDay());
        List<PriceBreakdownResponse.NightlyRate> nightly = new ArrayList<>();
        BigDecimal perUnitSubtotal = BigDecimal.ZERO;
        for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) {
            NightRate nr = nightlyRate(d, baseRate, weekendRate, overrides);
            nightly.add(PriceBreakdownResponse.NightlyRate.builder().date(d).rate(nr.rate).rateType(nr.type).build());
            perUnitSubtotal = perUnitSubtotal.add(nr.rate);
        }
        BigDecimal subtotal = scale(perUnitSubtotal.multiply(BigDecimal.valueOf(units)));

        BigDecimal pct = discountPct == null ? BigDecimal.ZERO : discountPct;
        BigDecimal discountAmount = scale(subtotal.multiply(pct).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        BigDecimal afterDiscount = subtotal.subtract(discountAmount);

        CouponResult coupon = applyCoupon(couponCode, afterDiscount, checkIn);
        BigDecimal afterCoupon = afterDiscount.subtract(coupon.amount);

        BigDecimal platformPct = props.getHotel().getPlatformFeePercent();
        BigDecimal platformFee = scale(afterCoupon.multiply(platformPct).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        BigDecimal serviceFee = scale(props.getHotel().getServiceFee());
        BigDecimal gstPct = props.getHotel().getGstPercent();
        BigDecimal taxAmount = scale(afterCoupon.multiply(gstPct).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));

        BigDecimal total = scale(afterCoupon.add(serviceFee).add(platformFee).add(taxAmount));

        return PriceBreakdownResponse.builder()
                .currency(currency == null ? "INR" : currency)
                .nights(nights)
                .rooms(units)
                .guests(guests)
                .extraBeds(0)
                .nightlyRates(nightly)
                .roomSubtotal(subtotal)
                .discountAmount(discountAmount)
                .couponCode(coupon.code)
                .couponAmount(coupon.amount)
                .extraGuestAmount(BigDecimal.ZERO)
                .extraBedAmount(BigDecimal.ZERO)
                .cleaningFee(BigDecimal.ZERO)
                .serviceFee(serviceFee)
                .platformFee(platformFee)
                .taxAmount(taxAmount)
                .taxPercent(gstPct)
                .securityDeposit(BigDecimal.ZERO)
                .total(total)
                .totalPayableWithDeposit(total)
                .build();
    }

    private void validateDates(LocalDate checkIn, LocalDate checkOut, int minStay, Integer maxStay) {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new BookingException("Check-out must be after check-in", HttpStatus.BAD_REQUEST);
        }
        int nights = (int) (checkOut.toEpochDay() - checkIn.toEpochDay());
        if (nights < minStay) {
            throw new BookingException("Minimum stay is " + minStay + " night(s)", HttpStatus.BAD_REQUEST);
        }
        if (maxStay != null && nights > maxStay) {
            throw new BookingException("Maximum stay is " + maxStay + " night(s)", HttpStatus.BAD_REQUEST);
        }
    }

    private NightRate nightlyRate(LocalDate date, BigDecimal baseRate, BigDecimal weekendRate, List<SeasonalPricing> overrides) {
        SeasonalPricing best = null;
        for (SeasonalPricing sp : overrides) {
            if (!date.isBefore(sp.getStartDate()) && !date.isAfter(sp.getEndDate())) {
                if (best == null || priority(sp.getPeriodType()) > priority(best.getPeriodType())) {
                    best = sp;
                }
            }
        }
        if (best != null) {
            return new NightRate(scale(best.getPrice()), best.getPeriodType().name());
        }
        boolean weekend = date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
        if (weekend && weekendRate != null && weekendRate.signum() > 0) {
            return new NightRate(scale(weekendRate), "WEEKEND");
        }
        return new NightRate(scale(baseRate), "BASE");
    }

    private int priority(PricingPeriodType t) {
        return switch (t) {
            case FESTIVAL -> 3;
            case SEASONAL -> 2;
            case WEEKEND -> 1;
        };
    }

    private CouponResult applyCoupon(String code, BigDecimal base, LocalDate reference) {
        if (code == null || code.isBlank()) {
            return new CouponResult(null, BigDecimal.ZERO);
        }
        Coupon coupon = couponRepository.findByCodeIgnoreCaseAndActiveTrueAndDeletedFalse(code.trim())
                .orElseThrow(() -> new BookingException("Invalid or expired coupon", HttpStatus.BAD_REQUEST));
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
        amount = scale(amount.min(base));
        return new CouponResult(coupon.getCode(), amount);
    }

    private BigDecimal scale(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v.setScale(2, RoundingMode.HALF_UP);
    }

    private record NightRate(BigDecimal rate, String type) {}
    private record CouponResult(String code, BigDecimal amount) {}
}
