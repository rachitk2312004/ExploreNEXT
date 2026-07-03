package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.CarCategory;
import com.explorenext.booking.enums.CarFleetStatus;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.enums.TransmissionType;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarUpsertRequest {
    @NotBlank @Size(max = 255) private String name;
    @Size(max = 120) private String brand, model;
    private Integer year;
    @Size(max = 64) private String registrationNumber;
    private CarCategory category;
    private FuelType fuelType;
    private TransmissionType transmission;
    @Min(1) private Integer seats;
    @Min(1) private Integer doors;
    private Integer luggageCapacity;
    private Boolean airConditioning, gps, bluetooth, childSeat;
    private String color;
    private BigDecimal hourlyRate, dailyRate, weeklyRate, monthlyRate;
    private CarFleetStatus status;
    private Boolean visible;
    private Instant maintenanceUntil;
    @Size(max = 1000) private String coverImageUrl;
}
