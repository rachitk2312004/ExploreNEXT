package com.explorenext.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.UUID;

/** Assign a specific vehicle + driver to a ride (conflict-checked). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignRideRequest {
    @NotNull
    private UUID vehicleId;
    @NotNull
    private UUID driverId;
}
