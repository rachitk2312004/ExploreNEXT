package com.explorenext.trip.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyHelplineResponse {
    private String name;
    private String number;
    private String countryCode;
    /** Always OFFICIAL_CONFIG — never fabricated facility numbers. */
    private String source;
}
