package com.explorenext.booking.dto.request;

import com.explorenext.booking.transport.rental.RentalType;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarFareQuoteRequest {
    @NotNull private UUID carId;
    @NotNull private RentalType rentalType;
    @NotNull private Instant pickupAt;
    @NotNull private Instant returnAt;
    private Boolean airportPickup;
    private Boolean airportReturn;
    private Boolean includeInsurance;
    @Size(max = 64) private String couponCode;
}
