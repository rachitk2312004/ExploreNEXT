package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/** Guest request to book a hotel room. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelBookingRequest {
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
    @Size(max = 255)
    private String guestName;
    @Email
    @Size(max = 255)
    private String guestEmail;
    @Size(max = 2000)
    private String notes;
    /** Idempotency key to prevent duplicate submissions. */
    @Size(max = 100)
    private String idempotencyKey;
}
