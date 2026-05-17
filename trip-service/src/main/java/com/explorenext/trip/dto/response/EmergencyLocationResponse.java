package com.explorenext.trip.dto.response;

import com.explorenext.trip.enums.EmergencyLocationType;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyLocationResponse {
    private UUID id;
    private String name;
    private EmergencyLocationType locationType;
    private Double latitude;
    private Double longitude;
    private BigDecimal distanceKm;
    private String phone;
    private String address;
}
