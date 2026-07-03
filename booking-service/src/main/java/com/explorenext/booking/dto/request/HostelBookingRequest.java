package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.HostelBookingType;
import com.explorenext.booking.enums.HostelGenderPolicy;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/** Guest request to book dorm beds or a private room. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelBookingRequest {
    @NotNull
    private HostelBookingType bookingType;
    /** Required for BED bookings. */
    private UUID dormId;
    /** Required for PRIVATE_ROOM bookings. */
    private UUID privateRoomId;

    @NotNull
    private LocalDate checkIn;
    @NotNull
    private LocalDate checkOut;

    /** Number of beds (BED) — at least 1. */
    @Min(1)
    private int beds = 1;
    /** Number of rooms (PRIVATE_ROOM) — at least 1. */
    @Min(1)
    private int rooms = 1;
    @Min(1)
    private int guests = 1;
    /** Guest gender; required to book a gender-restricted dorm. */
    private HostelGenderPolicy guestGender;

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
