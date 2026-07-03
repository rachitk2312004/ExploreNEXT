package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.VehicleCategory;
import com.explorenext.booking.enums.VehicleStatus;
import com.explorenext.booking.transport.enums.FuelType;
import com.explorenext.booking.transport.enums.TransmissionType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

/** Create/update a fleet vehicle, including its per-category fare rates. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleUpsertRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    @NotBlank
    @Size(max = 64)
    private String registrationNumber;
    @NotNull
    private VehicleCategory category;
    private FuelType fuelType;
    private TransmissionType transmission;
    @Min(1)
    @Max(60)
    private int seats;
    @Min(0)
    @Max(50)
    private int luggageCapacity;
    private boolean airConditioning;
    @Size(max = 64)
    private String color;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal baseFare;
    @NotNull
    @DecimalMin("0.0")
    private BigDecimal perKmRate;
    @DecimalMin("0.0")
    private BigDecimal perMinuteRate;

    private VehicleStatus status;
    private boolean visible;
    @Size(max = 1000)
    private String coverImageUrl;
}
