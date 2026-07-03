package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.response.PriceBreakdownResponse;
import com.explorenext.booking.entity.Coupon;
import com.explorenext.booking.entity.House;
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
 * Single source of truth for house/homestay pricing. Reuses the shared platform
 * fee/GST config, seasonal-pricing overrides, coupons, and {@link PriceBreakdownResponse}
 * so the quote and the persisted booking amount always match. Adds homestay
 * specifics: a flat cleaning fee, per-night extra-guest fee, and a refundable
 * security deposit (excluded from the payable total).
 */
@Service
@RequiredArgsConstructor
public class HousePricingService {
    private final AppProperties props;
    private final SeasonalPricingRepository seasonalPricingRepository;
    private final CouponRepository couponRepository;

    public PriceBreakdownResponse quote(House house, LocalDate checkIn, LocalDate checkOut, int guests, String couponCode) {
        validateDates(house, checkIn, checkOut);
        if (guests < 1) {
            throw new BookingException("At least one guest is required", HttpStatus.BAD_REQUEST);
        }
        if (guests > house.getMaxGuests()) {
            throw new BookingException("This property accommodates up to " + house.getMaxGuests() + " guest(s)",
                    HttpStatus.BAD_REQUEST);
        }
        int nights = (int) (checkOut.toEpochDay() - checkIn.toEpochDay());

        List<SeasonalPricing> overrides = seasonalPricingRepository
                .findByUnitTypeAndUnitIdAndDeletedFalse(AccommodationUnitType.HOUSE, house.getId());

        List<PriceBreakdownResponse.NightlyRate> nightly = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) {
            NightRate nr = nightlyRate(house, d, overrides);
            nightly.add(PriceBreakdownResponse.NightlyRate.builder().date(d).rate(nr.rate).rateType(nr.type).build());
            subtotal = subtotal.add(nr.rate);
        }
        subtotal = scale(subtotal);

        BigDecimal discountPct = house.getDiscountPercent() == null ? BigDecimal.ZERO : house.getDiscountPercent();
        BigDecimal discountAmount = scale(subtotal.multiply(discountPct).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        BigDecimal afterDiscount = subtotal.subtract(discountAmount);

        CouponResult coupon = applyCoupon(couponCode, afterDiscount, checkIn);
        BigDecimal afterCoupon = afterDiscount.subtract(coupon.amount);

        int extraGuests = Math.max(0, guests - house.getBaseGuests());
        BigDecimal extraGuestPrice = house.getExtraGuestFee() == null ? BigDecimal.ZERO : house.getExtraGuestFee();
        BigDecimal extraGuestAmount = scale(extraGuestPrice.multiply(BigDecimal.valueOf((long) extraGuests * nights)));

        BigDecimal cleaningFee = house.getCleaningFee() == null ? BigDecimal.ZERO : scale(house.getCleaningFee());

        BigDecimal taxableBase = afterCoupon.add(extraGuestAmount).add(cleaningFee);
        BigDecimal platformPct = props.getHotel().getPlatformFeePercent();
        BigDecimal platformFee = scale(afterCoupon.multiply(platformPct).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        BigDecimal serviceFee = scale(props.getHotel().getServiceFee());
        BigDecimal gstPct = props.getHotel().getGstPercent();
        BigDecimal taxAmount = scale(taxableBase.multiply(gstPct).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));

        BigDecimal securityDeposit = house.getSecurityDeposit() == null ? BigDecimal.ZERO : scale(house.getSecurityDeposit());

        BigDecimal total = scale(afterCoupon.add(extraGuestAmount).add(cleaningFee)
                .add(serviceFee).add(platformFee).add(taxAmount));

        return PriceBreakdownResponse.builder()
                .currency(house.getCurrency() == null ? "INR" : house.getCurrency())
                .nights(nights)
                .rooms(1)
                .guests(guests)
                .extraBeds(0)
                .nightlyRates(nightly)
                .roomSubtotal(subtotal)
                .discountAmount(discountAmount)
                .couponCode(coupon.code)
                .couponAmount(coupon.amount)
                .extraGuestAmount(extraGuestAmount)
                .extraBedAmount(BigDecimal.ZERO)
                .cleaningFee(cleaningFee)
                .serviceFee(serviceFee)
                .platformFee(platformFee)
                .taxAmount(taxAmount)
                .taxPercent(gstPct)
                .securityDeposit(securityDeposit)
                .total(total)
                .totalPayableWithDeposit(scale(total.add(securityDeposit)))
                .build();
    }

    /** Nightly rate + rate-type for a single date, used by the availability calendar. */
    public PriceBreakdownResponse.NightlyRate nightlyRateFor(House house, LocalDate date) {
        List<SeasonalPricing> overrides = seasonalPricingRepository
                .findByUnitTypeAndUnitIdAndDeletedFalse(AccommodationUnitType.HOUSE, house.getId());
        NightRate nr = nightlyRate(house, date, overrides);
        return PriceBreakdownResponse.NightlyRate.builder().date(date).rate(nr.rate).rateType(nr.type).build();
    }

    private void validateDates(House house, LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new BookingException("Check-out must be after check-in", HttpStatus.BAD_REQUEST);
        }
        int nights = (int) (checkOut.toEpochDay() - checkIn.toEpochDay());
        if (nights < house.getMinStayNights()) {
            throw new BookingException("Minimum stay is " + house.getMinStayNights() + " night(s)", HttpStatus.BAD_REQUEST);
        }
        if (house.getMaxStayNights() != null && nights > house.getMaxStayNights()) {
            throw new BookingException("Maximum stay is " + house.getMaxStayNights() + " night(s)", HttpStatus.BAD_REQUEST);
        }
    }

    private NightRate nightlyRate(House house, LocalDate date, List<SeasonalPricing> overrides) {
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
        if (weekend && house.getWeekendPrice() != null && house.getWeekendPrice().signum() > 0) {
            return new NightRate(scale(house.getWeekendPrice()), "WEEKEND");
        }
        return new NightRate(scale(house.getBasePrice()), "BASE");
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
