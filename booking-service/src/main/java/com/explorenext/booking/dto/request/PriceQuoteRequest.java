package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/** Pricing quote request for a room over a stay. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceQuoteRequest {
    @NotNull
    private UUID roomId;
    @NotNull
    private LocalDate checkIn;
    @NotNull
    private LocalDate checkOut;
    @Min(1)
    private int rooms = 1;
    @Min(1)
    private int guests = 1;
    @Min(0)
    private int extraBeds = 0;
    private String couponCode;
}
