package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
public class ReserveBookingRequest {
    @NotNull
    private UUID inventoryId;
    @NotNull
    private Instant checkIn;
    @NotNull
    private Instant checkOut;
    @Positive
    private int quantity = 1;
    @Positive
    private int guestCount = 1;
    private String notes;
}
