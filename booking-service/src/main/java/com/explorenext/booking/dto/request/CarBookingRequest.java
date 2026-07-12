package com.explorenext.booking.dto.request;

import com.explorenext.booking.transport.rental.RentalType;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarBookingRequest {
    @NotNull private UUID carId;
    @NotNull private RentalType rentalType;
    @NotNull private Instant pickupAt;
    @NotNull private Instant returnAt;
    @Size(max = 255) private String pickupLocation, dropoffLocation;
    private Boolean airportPickup;
    private Boolean airportReturn;
    private Boolean includeInsurance;
    @Size(max = 64) private String couponCode;
    @Size(max = 255) private String guestName;
    @Size(max = 40) private String guestPhone;
    @Size(max = 1000) private String notes;
    /** Client idempotency key to prevent duplicate bookings from retries. */
    @Size(max = 100) private String idempotencyKey;
}
