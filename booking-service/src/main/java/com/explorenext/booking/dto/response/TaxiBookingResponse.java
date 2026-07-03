package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.RideServiceType;
import com.explorenext.booking.enums.RideStatus;
import com.explorenext.booking.enums.VehicleCategory;
import com.explorenext.booking.transport.fare.FareBreakdownResponse;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxiBookingResponse {
    private UUID id;
    private UUID userId;
    private UUID operatorId;
    private String operatorName;
    private UUID vehicleId;
    private String vehicleName;
    private VehicleCategory vehicleCategory;
    private UUID driverId;
    private String driverName;
    private String driverPhone;

    private RideServiceType serviceType;
    private VehicleCategory requestedCategory;
    private RideStatus status;

    private String pickupAddress;
    private Double pickupLat;
    private Double pickupLng;
    private String destinationAddress;
    private Double destinationLat;
    private Double destinationLng;

    private Instant scheduledAt;
    private boolean scheduledNow;
    private int passengers;
    private Integer rentalHours;
    private BigDecimal estimatedDistanceKm;
    private Integer estimatedDurationMinutes;

    private String currency;
    private BigDecimal totalAmount;
    private FareBreakdownResponse fare;

    private String guestName;
    private String guestPhone;
    private String notes;

    private Instant acceptedAt;
    private Instant assignedAt;
    private Instant arrivingAt;
    private Instant startedAt;
    private Instant completedAt;
    private Instant cancelledAt;
    private String cancellationReason;
    private Instant createdAt;
}
