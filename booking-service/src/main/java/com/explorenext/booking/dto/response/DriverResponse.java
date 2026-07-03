package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.DriverVerificationStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverResponse {
    private UUID id;
    private UUID operatorId;
    private String name;
    private String licenseNumber;
    private String phone;
    private List<String> languages;
    private int experienceYears;
    private BigDecimal rating;
    private UUID assignedVehicleId;
    private String assignedVehicleName;
    private DriverVerificationStatus verificationStatus;
    private boolean available;
    private boolean active;
    private String photoUrl;
    private Instant createdAt;
    private Instant updatedAt;
}
