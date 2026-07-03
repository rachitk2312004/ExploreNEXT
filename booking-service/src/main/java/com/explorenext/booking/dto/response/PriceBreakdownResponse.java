package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Detailed pricing breakdown returned by the single-source pricing engine.
 * Every backend endpoint (quote, booking) uses the same object so amounts match.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceBreakdownResponse {
    private String currency;
    private int nights;
    private int rooms;
    private int guests;
    private int extraBeds;

    private List<NightlyRate> nightlyRates;

    /** Sum of nightly rates × rooms (before discounts/taxes/fees). */
    private BigDecimal roomSubtotal;
    private BigDecimal discountAmount;
    private String couponCode;
    private BigDecimal couponAmount;
    private BigDecimal extraGuestAmount;
    private BigDecimal extraBedAmount;
    private BigDecimal cleaningFee;
    private BigDecimal serviceFee;
    private BigDecimal platformFee;
    /** GST / taxes. */
    private BigDecimal taxAmount;
    private BigDecimal taxPercent;
    private BigDecimal securityDeposit;

    /** Payable total (excludes refundable security deposit). */
    private BigDecimal total;
    /** total + securityDeposit, collected at checkout if configured. */
    private BigDecimal totalPayableWithDeposit;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NightlyRate {
        private LocalDate date;
        private BigDecimal rate;
        /** BASE | WEEKEND | SEASONAL | FESTIVAL */
        private String rateType;
    }
}
