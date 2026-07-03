package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/** Live pricing-quote request for an entire house over a date range. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HouseQuoteRequest {
    @NotNull
    private UUID houseId;
    @NotNull
    private LocalDate checkIn;
    @NotNull
    private LocalDate checkOut;
    @Min(1)
    private int guests = 1;
    private String couponCode;
}
