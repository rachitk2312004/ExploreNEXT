package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.RideServiceType;
import com.explorenext.booking.enums.VehicleCategory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Book a taxi ride. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxiBookingRequest {
    @NotNull
    private UUID operatorId;
    /** Preferred vehicle; if absent, an active vehicle matching {@code requestedCategory} is used. */
    private UUID vehicleId;
    private VehicleCategory requestedCategory;
    @NotNull
    private RideServiceType serviceType;

    @NotBlank
    @Size(max = 512)
    private String pickupAddress;
    private Double pickupLat;
    private Double pickupLng;
    @Size(max = 512)
    private String destinationAddress;
    private Double destinationLat;
    private Double destinationLng;
    private BigDecimal distanceKm;

    /** When null and {@code scheduleNow} is true, the ride is scheduled for now. */
    private Instant scheduledAt;
    private boolean scheduleNow;
    @Min(1)
    private int passengers;
    private Integer rentalHours;
    private Integer waitingMinutes;
    private BigDecimal tollAmount;
    @Size(max = 64)
    private String couponCode;

    @Size(max = 255)
    private String guestName;
    @Size(max = 40)
    private String guestPhone;
    @Size(max = 2000)
    private String notes;

    /** Client idempotency key to prevent duplicate bookings from retries. */
    @Size(max = 100)
    private String idempotencyKey;
}
