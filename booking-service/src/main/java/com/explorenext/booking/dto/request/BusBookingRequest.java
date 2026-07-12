package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusBookingRequest {
    @NotNull
    private UUID tripId;
    @NotEmpty
    private List<SeatSelectionRequest> seats;
    @Size(max = 255)
    private String boardingPoint;
    @Size(max = 255)
    private String droppingPoint;
    @Size(max = 64)
    private String couponCode;
    @Size(max = 255)
    private String guestName;
    @Size(max = 40)
    private String guestPhone;
    @Size(max = 1000)
    private String notes;
    /** Client idempotency key to prevent duplicate bookings from retries. */
    @Size(max = 100)
    private String idempotencyKey;
}
