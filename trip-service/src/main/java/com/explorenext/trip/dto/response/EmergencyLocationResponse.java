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
    /** Present only when the places provider returned a phone number. */
    private String phone;
    private String address;
    /** GOOGLE_PLACES when from provider; never fabricated. */
    private String source;
    private String providerPlaceId;
    private boolean phoneVerified;
}
