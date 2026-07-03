package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/** Guest request to book an entire house / homestay. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HouseBookingRequest {
    @NotNull
    private UUID houseId;
    @NotNull
    private LocalDate checkIn;
    @NotNull
    private LocalDate checkOut;
    @Min(1)
    private int guests = 1;

    private String couponCode;
    @Size(max = 255)
    private String guestName;
    @Email
    @Size(max = 255)
    private String guestEmail;
    @Size(max = 2000)
    private String notes;
    @Size(max = 100)
    private String idempotencyKey;
}
