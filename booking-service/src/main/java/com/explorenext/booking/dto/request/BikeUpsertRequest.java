package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.BikeCategory;
import com.explorenext.booking.enums.BikeFleetStatus;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.enums.TransmissionType;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BikeUpsertRequest {
    @NotBlank @Size(max = 255) private String name;
    @Size(max = 120) private String brand, model;
    private Integer year;
    @Size(max = 64) private String registrationNumber;
    private BikeCategory category;
    private Integer engineCc;
    private FuelType fuelType;
    private TransmissionType transmission;
    private Boolean helmetIncluded, topBox, mobileHolder, abs;
    private BigDecimal mileage;
    private String color;
    private BigDecimal hourlyRate, halfDayRate, fullDayRate, weeklyRate, monthlyRate;
    private BikeFleetStatus status;
    private Boolean visible;
    private Instant maintenanceUntil;
    @Size(max = 1000) private String coverImageUrl;
}
