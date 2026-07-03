package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.HotelBookingStatus;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelBookingResponse {
    private UUID id;
    private UUID userId;
    private UUID hotelId;
    private String hotelName;
    private UUID roomId;
    private String roomName;
    private HotelBookingStatus status;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private int nights;
    private int roomsCount;
    private int guestCount;
    private int extraBeds;
    private String guestName;
    private String guestEmail;
    private String notes;
    private String currency;
    private PriceBreakdownResponse pricing;
    private Instant confirmedAt;
    private Instant cancelledAt;
    private String cancellationReason;
    private Instant checkedInAt;
    private Instant checkedOutAt;
    private Instant holdExpiresAt;
    private Instant createdAt;
}
