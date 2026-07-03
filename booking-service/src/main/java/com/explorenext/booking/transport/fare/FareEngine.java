package com.explorenext.booking.transport.fare;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Single source of truth for transport fare calculation. Pure and stateless: it turns a
 * {@link FareQuote} into a {@link FareBreakdownResponse}. Reused unchanged by taxi, bus,
 * bike rental, and car rental — each vertical only differs in how it builds the FareQuote.
 *
 * <p>Order of operations:
 * <pre>
 *   rideFare   = baseFare + distanceKm*perKmRate + minutes*perMinuteRate
 *   surge      = rideFare * (surgeMultiplier - 1)
 *   night      = (rideFare+surge) * nightSurchargePercent%      (night rides only)
 *   gross      = rideFare + surge + night + airport + waiting + toll
 *   subtotal   = max(gross, minimumFare)
 *   afterCoupon= subtotal - coupon
 *   platformFee= afterCoupon * platformFeePercent%
 *   tax        = afterCoupon * gstPercent%
 *   total      = afterCoupon + platformFee + tax
 * </pre>
 */
@Service
public class FareEngine {

    public FareBreakdownResponse calculate(FareQuote q) {
        BigDecimal baseFare = nz(q.getBaseFare());
        BigDecimal distanceFare = scale(nz(q.getDistanceKm()).multiply(nz(q.getPerKmRate())));
        BigDecimal timeFare = scale(BigDecimal.valueOf(q.getDurationMinutes()).multiply(nz(q.getPerMinuteRate())));
        BigDecimal rideFare = scale(baseFare.add(distanceFare).add(timeFare));

        BigDecimal surgeMultiplier = q.getSurgeMultiplier() == null || q.getSurgeMultiplier().signum() <= 0
                ? BigDecimal.ONE : q.getSurgeMultiplier();
        BigDecimal surgeAmount = surgeMultiplier.compareTo(BigDecimal.ONE) > 0
                ? scale(rideFare.multiply(surgeMultiplier.subtract(BigDecimal.ONE)))
                : BigDecimal.ZERO;
        BigDecimal surgedFare = rideFare.add(surgeAmount);

        BigDecimal nightCharge = q.isNightRide()
                ? scale(surgedFare.multiply(nz(q.getNightSurchargePercent())).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP))
                : BigDecimal.ZERO;
        BigDecimal airportCharge = q.isAirportRide() ? scale(nz(q.getAirportSurcharge())) : BigDecimal.ZERO;
        BigDecimal waitingCharge = scale(BigDecimal.valueOf(q.getWaitingMinutes()).multiply(nz(q.getWaitingChargePerMinute())));
        BigDecimal toll = scale(nz(q.getTollAmount()));

        BigDecimal gross = surgedFare.add(nightCharge).add(airportCharge).add(waitingCharge).add(toll);
        BigDecimal minimumFare = nz(q.getMinimumFare());
        BigDecimal subtotal = gross.max(minimumFare);

        BigDecimal coupon = scale(nz(q.getCouponAmount()).min(subtotal));
        BigDecimal afterCoupon = subtotal.subtract(coupon);

        BigDecimal platformFee = scale(afterCoupon.multiply(nz(q.getPlatformFeePercent()))
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        BigDecimal gstPercent = nz(q.getGstPercent());
        BigDecimal taxAmount = scale(afterCoupon.multiply(gstPercent).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));

        BigDecimal total = scale(afterCoupon.add(platformFee).add(taxAmount));

        return FareBreakdownResponse.builder()
                .currency(q.getCurrency() == null ? "INR" : q.getCurrency())
                .distanceKm(scale(nz(q.getDistanceKm())))
                .durationMinutes(q.getDurationMinutes())
                .baseFare(scale(baseFare))
                .distanceFare(distanceFare)
                .timeFare(timeFare)
                .surgeMultiplier(surgeMultiplier)
                .surgeAmount(surgeAmount)
                .nightCharge(nightCharge)
                .airportCharge(airportCharge)
                .waitingCharge(waitingCharge)
                .tollAmount(toll)
                .fareSubtotal(scale(subtotal))
                .couponCode(coupon.signum() > 0 ? q.getCouponCode() : null)
                .couponAmount(coupon)
                .platformFee(platformFee)
                .taxAmount(taxAmount)
                .taxPercent(gstPercent)
                .total(total)
                .build();
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private BigDecimal scale(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v.setScale(2, RoundingMode.HALF_UP);
    }
}
