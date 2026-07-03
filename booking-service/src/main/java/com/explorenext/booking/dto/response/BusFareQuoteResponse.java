package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BusFareQuoteResponse {
    private String currency;
    private BigDecimal baseFare;
    private BigDecimal distanceFare;
    private BigDecimal seatClassSurcharge;
    private BigDecimal weekendSurcharge;
    private BigDecimal seasonalSurcharge;
    private BigDecimal fareSubtotal;
    private String couponCode;
    private BigDecimal couponAmount;
    private BigDecimal platformFee;
    private BigDecimal taxAmount;
    private BigDecimal total;
    private List<SeatFareLineResponse> seatLines;
}
