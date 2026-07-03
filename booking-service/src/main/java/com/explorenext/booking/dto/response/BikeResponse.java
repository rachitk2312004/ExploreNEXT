package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.BikeCategory;
import com.explorenext.booking.enums.BikeFleetStatus;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.enums.TransmissionType;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BikeResponse {
    private UUID id, operatorId;
    private String name, brand, model, registrationNumber, color, coverImageUrl;
    private Integer year, engineCc;
    private BikeCategory category;
    private FuelType fuelType;
    private TransmissionType transmission;
    private boolean helmetIncluded, topBox, mobileHolder, abs;
    private BigDecimal mileage;
    private BigDecimal hourlyRate, halfDayRate, fullDayRate, weeklyRate, monthlyRate;
    private BikeFleetStatus status;
    private boolean visible;
    private Instant maintenanceUntil;
    private List<PropertyImageResponse> images;
    private Instant createdAt;
}
