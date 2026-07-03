package com.explorenext.booking.transport.fare;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Provider-agnostic input to {@link FareEngine}. Every transport vertical builds one
 * of these from its own pricing config (operator + vehicle category) so the fare maths
 * lives in exactly one place.
 */
@Data
@Builder
public class FareQuote {
    @Builder.Default
    private String currency = "INR";

    // ── Core ride fare ──
    @Builder.Default
    private BigDecimal baseFare = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal distanceKm = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal perKmRate = BigDecimal.ZERO;
    @Builder.Default
    private int durationMinutes = 0;
    @Builder.Default
    private BigDecimal perMinuteRate = BigDecimal.ZERO;

    // ── Surcharges ──
    /** Multiplier applied to the core ride fare; 1.0 (or null) means no surge. */
    @Builder.Default
    private BigDecimal surgeMultiplier = BigDecimal.ONE;
    /** When true, the night-surcharge percent is applied to the surged ride fare. */
    @Builder.Default
    private boolean nightRide = false;
    @Builder.Default
    private BigDecimal nightSurchargePercent = BigDecimal.ZERO;
    /** Flat airport pickup/drop fee, applied for airport service types. */
    @Builder.Default
    private BigDecimal airportSurcharge = BigDecimal.ZERO;
    private boolean airportRide;
    @Builder.Default
    private int waitingMinutes = 0;
    @Builder.Default
    private BigDecimal waitingChargePerMinute = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal tollAmount = BigDecimal.ZERO;
    /** Floor applied to the pre-fee fare. */
    @Builder.Default
    private BigDecimal minimumFare = BigDecimal.ZERO;

    // ── Discounts & platform fees ──
    private String couponCode;
    @Builder.Default
    private BigDecimal couponAmount = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal platformFeePercent = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal gstPercent = BigDecimal.ZERO;
}
