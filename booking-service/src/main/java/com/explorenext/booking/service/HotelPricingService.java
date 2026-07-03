package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.response.PriceBreakdownResponse;
import com.explorenext.booking.entity.Coupon;
import com.explorenext.booking.entity.HotelRoom;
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
 * Single source of truth for hotel room pricing. Every endpoint (quote + booking)
 * calls {@link #quote} so persisted amounts always match what the guest was shown.
 */
@Service
@RequiredArgsConstructor
public class HotelPricingService {
    private final AppProperties props;
    private final SeasonalPricingRepository seasonalPricingRepository;
    private final CouponRepository couponRepository;

    public PriceBreakdownResponse quote(HotelRoom room, LocalDate checkIn, LocalDate checkOut,
                                        int rooms, int guests, int extraBeds, String couponCode) {
        validateDates(room, checkIn, checkOut);
        if (rooms < 1) {
            throw new BookingException("At least one room is required", HttpStatus.BAD_REQUEST);
        }
        int nights = (int) (checkOut.toEpochDay() - checkIn.toEpochDay());

        List<SeasonalPricing> overrides = seasonalPricingRepository
                .findByUnitTypeAndUnitIdAndDeletedFalse(AccommodationUnitType.HOTEL_ROOM, room.getId());

        List<PriceBreakdownResponse.NightlyRate> nightly = new ArrayList<>();
        BigDecimal perRoomSubtotal = BigDecimal.ZERO;
        for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) {
            NightRate nr = nightlyRate(room, d, overrides);
            nightly.add(PriceBreakdownResponse.NightlyRate.builder()
                    .date(d).rate(nr.rate).rateType(nr.type).build());
            perRoomSubtotal = perRoomSubtotal.add(nr.rate);
        }

        BigDecimal roomSubtotal = scale(perRoomSubtotal.multiply(BigDecimal.valueOf(rooms)));

        // Room-level percentage discount
        BigDecimal discountPct = room.getDiscountPercent() == null ? BigDecimal.ZERO : room.getDiscountPercent();
        BigDecimal discountAmount = scale(roomSubtotal.multiply(discountPct).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        BigDecimal afterDiscount = roomSubtotal.subtract(discountAmount);

        // Coupon (applied after room discount)
        CouponResult coupon = applyCoupon(couponCode, afterDiscount, checkIn);
        BigDecimal afterCoupon = afterDiscount.subtract(coupon.amount);

        // Extra beds / guests (per night)
        BigDecimal extraBedPrice = room.getExtraBedPrice() == null ? BigDecimal.ZERO : room.getExtraBedPrice();
        BigDecimal extraBedAmount = scale(extraBedPrice.multiply(BigDecimal.valueOf((long) extraBeds * nights)));

        int includedGuests = room.getMaxGuests() * rooms;
        int extraGuests = Math.max(0, guests - includedGuests);
        BigDecimal extraGuestPrice = room.getExtraGuestPrice() == null ? BigDecimal.ZERO : room.getExtraGuestPrice();
        BigDecimal extraGuestAmount = scale(extraGuestPrice.multiply(BigDecimal.valueOf((long) extraGuests * nights)));

        BigDecimal cleaningFee = BigDecimal.ZERO; // hotels include housekeeping in nightly rate

        // Fees + taxes
        BigDecimal taxableBase = afterCoupon.add(extraBedAmount).add(extraGuestAmount);
        BigDecimal platformPct = props.getHotel().getPlatformFeePercent();
        BigDecimal platformFee = scale(afterCoupon.multiply(platformPct).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        BigDecimal serviceFee = scale(props.getHotel().getServiceFee());
        BigDecimal gstPct = props.getHotel().getGstPercent();
        BigDecimal taxAmount = scale(taxableBase.multiply(gstPct).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));

        BigDecimal securityDeposit = room.getSecurityDeposit() == null
                ? BigDecimal.ZERO
                : scale(room.getSecurityDeposit().multiply(BigDecimal.valueOf(rooms)));

        BigDecimal total = scale(afterCoupon
                .add(extraBedAmount).add(extraGuestAmount)
                .add(cleaningFee).add(serviceFee).add(platformFee).add(taxAmount));

        return PriceBreakdownResponse.builder()
                .currency(room.getCurrency() == null ? "INR" : room.getCurrency())
                .nights(nights)
                .rooms(rooms)
                .guests(guests)
                .extraBeds(extraBeds)
                .nightlyRates(nightly)
                .roomSubtotal(roomSubtotal)
                .discountAmount(discountAmount)
                .couponCode(coupon.code)
                .couponAmount(coupon.amount)
                .extraGuestAmount(extraGuestAmount)
                .extraBedAmount(extraBedAmount)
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
    public PriceBreakdownResponse.NightlyRate nightlyRateFor(HotelRoom room, LocalDate date) {
        List<SeasonalPricing> overrides = seasonalPricingRepository
                .findByUnitTypeAndUnitIdAndDeletedFalse(AccommodationUnitType.HOTEL_ROOM, room.getId());
        NightRate nr = nightlyRate(room, date, overrides);
        return PriceBreakdownResponse.NightlyRate.builder().date(date).rate(nr.rate).rateType(nr.type).build();
    }

    private void validateDates(HotelRoom room, LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new BookingException("Check-out must be after check-in", HttpStatus.BAD_REQUEST);
        }
        int nights = (int) (checkOut.toEpochDay() - checkIn.toEpochDay());
        if (nights < room.getMinStayNights()) {
            throw new BookingException("Minimum stay is " + room.getMinStayNights() + " night(s)", HttpStatus.BAD_REQUEST);
        }
        if (room.getMaxStayNights() != null && nights > room.getMaxStayNights()) {
            throw new BookingException("Maximum stay is " + room.getMaxStayNights() + " night(s)", HttpStatus.BAD_REQUEST);
        }
    }

    private NightRate nightlyRate(HotelRoom room, LocalDate date, List<SeasonalPricing> overrides) {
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
        if (weekend && room.getWeekendPrice() != null && room.getWeekendPrice().signum() > 0) {
            return new NightRate(scale(room.getWeekendPrice()), "WEEKEND");
        }
        return new NightRate(scale(room.getBasePrice()), "BASE");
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
