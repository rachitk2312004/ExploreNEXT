package com.explorenext.booking.dto.response;

import com.explorenext.booking.transport.rental.RentalType;
import lombok.*;
import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarFareQuoteResponse {
    private String currency;
    private RentalType rentalType;
    private BigDecimal baseRental, weekendSurcharge, seasonalSurcharge, airportSurcharge, insuranceAmount, extraKmCharge;
    private BigDecimal fareSubtotal, couponAmount, platformFee, taxAmount, depositAmount, total;
    private String couponCode;
}
