package com.explorenext.booking.transport.rental;

import com.explorenext.booking.transport.fare.FareQuote;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Builds a {@link FareQuote} from rental rate cards. Shared by bike and car rental;
 * verticals map operator/bike rates into {@link RentalRateCard}.
 */
@Component
public class RentalFareBuilder {

    @lombok.Data
    @lombok.Builder
    public static class RentalRateCard {
        private String currency;
        private BigDecimal hourlyRate;
        private BigDecimal halfDayRate;
        private BigDecimal fullDayRate;
        private BigDecimal weeklyRate;
        private BigDecimal monthlyRate;
        private BigDecimal weekendSurchargePercent;
        private BigDecimal seasonalMultiplier;
        private BigDecimal platformFeePercent;
        private BigDecimal gstPercent;
        private BigDecimal depositFlat;
        private BigDecimal depositPercent;
        private BigDecimal lateFeePerHour;
    }

    public record RentalFareInput(RentalType type, RentalPeriod period, RentalRateCard rates,
                                  boolean weekend, BigDecimal couponAmount, String couponCode,
                                  long extraKm, BigDecimal extraKmRate, RentalSurcharges surcharges) {
        public RentalFareInput(RentalType type, RentalPeriod period, RentalRateCard rates,
                               boolean weekend, BigDecimal couponAmount, String couponCode,
                               long extraKm, BigDecimal extraKmRate) {
            this(type, period, rates, weekend, couponAmount, couponCode, extraKm, extraKmRate, RentalSurcharges.none());
        }
    }

    public record RentalFareResult(FareQuote fareQuote, BigDecimal baseRental, BigDecimal weekendSurcharge,
                                 BigDecimal seasonalSurcharge, BigDecimal extraKmCharge, RentalSurcharges surcharges,
                                 Deposit deposit) {}

    public RentalFareResult build(RentalFareInput input) {
        RentalRateCard r = input.rates();
        BigDecimal base = baseRental(input.type(), input.period(), r);
        BigDecimal extraKm = BigDecimal.valueOf(input.extraKm()).multiply(nz(input.extraKmRate()));
        BigDecimal pre = base.add(extraKm);

        BigDecimal weekend = input.weekend()
                ? scale(pre.multiply(nz(r.getWeekendSurchargePercent())).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP))
                : BigDecimal.ZERO;
        BigDecimal seasonalMult = nz(r.getSeasonalMultiplier());
        BigDecimal seasonal = seasonalMult.compareTo(BigDecimal.ONE) > 0
                ? scale(pre.multiply(seasonalMult.subtract(BigDecimal.ONE)))
                : BigDecimal.ZERO;

        RentalSurcharges surcharges = input.surcharges() == null ? RentalSurcharges.none() : input.surcharges();
        BigDecimal packed = pre.add(weekend).add(seasonal).add(surcharges.total());
        BigDecimal coupon = nz(input.couponAmount()).min(packed);

        FareQuote quote = FareQuote.builder()
                .currency(r.getCurrency() == null ? "INR" : r.getCurrency())
                .baseFare(packed)
                .couponCode(coupon.signum() > 0 ? input.couponCode() : null)
                .couponAmount(coupon)
                .platformFeePercent(nz(r.getPlatformFeePercent()))
                .gstPercent(nz(r.getGstPercent()))
                .build();

        BigDecimal depositAmt = computeDeposit(packed, r);
        Deposit deposit = Deposit.builder()
                .flatAmount(r.getDepositFlat())
                .percentOfFare(r.getDepositPercent())
                .computedAmount(depositAmt)
                .refundable(true)
                .build();

        return new RentalFareResult(quote, base, weekend, seasonal, extraKm, surcharges, deposit);
    }

    public LateFee computeLateFee(Instant scheduledReturn, Instant actualReturn, BigDecimal ratePerHour) {
        if (actualReturn == null || !actualReturn.isAfter(scheduledReturn)) {
            return LateFee.builder().scheduledReturnAt(scheduledReturn).actualReturnAt(actualReturn)
                    .lateHours(0).ratePerHour(ratePerHour).total(BigDecimal.ZERO).build();
        }
        long hours = java.time.Duration.between(scheduledReturn, actualReturn).toHours();
        if (hours < 1) hours = 1;
        BigDecimal total = nz(ratePerHour).multiply(BigDecimal.valueOf(hours)).setScale(2, RoundingMode.HALF_UP);
        return LateFee.builder()
                .scheduledReturnAt(scheduledReturn)
                .actualReturnAt(actualReturn)
                .lateHours(hours)
                .ratePerHour(ratePerHour)
                .total(total)
                .build();
    }

    private BigDecimal baseRental(RentalType type, RentalPeriod period, RentalRateCard r) {
        return switch (type) {
            case HOURLY -> nz(r.getHourlyRate()).multiply(BigDecimal.valueOf(period.hours()));
            case HALF_DAY -> nz(r.getHalfDayRate());
            case FULL_DAY -> nz(r.getFullDayRate()).multiply(BigDecimal.valueOf(period.days()));
            case WEEKLY -> nz(r.getWeeklyRate()).multiply(BigDecimal.valueOf(period.weeks()));
            case MONTHLY -> nz(r.getMonthlyRate()).multiply(BigDecimal.valueOf(Math.max(1, period.days() / 30)));
        };
    }

    private BigDecimal computeDeposit(BigDecimal fare, RentalRateCard r) {
        BigDecimal flat = nz(r.getDepositFlat());
        BigDecimal pct = r.getDepositPercent() != null && r.getDepositPercent().signum() > 0
                ? fare.multiply(r.getDepositPercent()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        return flat.max(pct);
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private BigDecimal scale(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
