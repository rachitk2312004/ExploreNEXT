package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.HostelBookingType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/** Live pricing quote request for dorm beds or a private room. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelQuoteRequest {
    @NotNull
    private HostelBookingType bookingType;
    private UUID dormId;
    private UUID privateRoomId;
    @NotNull
    private LocalDate checkIn;
    @NotNull
    private LocalDate checkOut;
    @Min(1)
    private int beds = 1;
    @Min(1)
    private int rooms = 1;
    @Min(1)
    private int guests = 1;
    private String couponCode;
}
