package com.explorenext.booking.transport.fare;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;

/**
 * Complete, itemised fare breakdown returned by {@link FareEngine} and persisted on a
 * transport booking. Shared by taxi/bus/bike/car so the quote always matches the charge.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FareBreakdownResponse {
    private String currency;
    private BigDecimal distanceKm;
    private int durationMinutes;

    private BigDecimal baseFare;
    private BigDecimal distanceFare;
    private BigDecimal timeFare;
    private BigDecimal surgeMultiplier;
    private BigDecimal surgeAmount;
    private BigDecimal nightCharge;
    private BigDecimal airportCharge;
    private BigDecimal waitingCharge;
    private BigDecimal tollAmount;

    /** Sum of fare + surcharges, after the minimum-fare floor, before discounts/fees. */
    private BigDecimal fareSubtotal;
    private String couponCode;
    private BigDecimal couponAmount;
    private BigDecimal platformFee;
    private BigDecimal taxAmount;
    private BigDecimal taxPercent;

    private BigDecimal total;
}
