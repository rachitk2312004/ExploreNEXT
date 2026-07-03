package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.CarCategory;
import com.explorenext.booking.enums.CarFleetStatus;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.enums.TransmissionType;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarResponse {
    private UUID id, operatorId;
    private String name, brand, model, registrationNumber, color, coverImageUrl;
    private Integer year;
    private CarCategory category;
    private FuelType fuelType;
    private TransmissionType transmission;
    private int seats, doors;
    private Integer luggageCapacity;
    private boolean airConditioning, gps, bluetooth, childSeat;
    private BigDecimal hourlyRate, dailyRate, weeklyRate, monthlyRate;
    private CarFleetStatus status;
    private boolean visible;
    private Instant maintenanceUntil;
    private List<PropertyImageResponse> images;
    private Instant createdAt;
}
