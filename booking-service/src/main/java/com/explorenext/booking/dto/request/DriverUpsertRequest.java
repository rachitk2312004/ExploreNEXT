package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.DriverVerificationStatus;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Create/update a driver record. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DriverUpsertRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    @NotBlank
    @Size(max = 120)
    private String licenseNumber;
    @Size(max = 40)
    private String phone;
    private List<String> languages;
    @Min(0)
    @Max(70)
    private int experienceYears;
    @DecimalMin("0.0")
    @DecimalMax("5.0")
    private BigDecimal rating;
    private UUID assignedVehicleId;
    private DriverVerificationStatus verificationStatus;
    private boolean available;
    private boolean active;
    @Size(max = 1000)
    private String photoUrl;
}
