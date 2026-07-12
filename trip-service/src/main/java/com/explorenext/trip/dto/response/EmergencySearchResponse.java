package com.explorenext.trip.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmergencySearchResponse {
    @Builder.Default
    private List<EmergencyLocationResponse> locations = new ArrayList<>();
    @Builder.Default
    private List<EmergencyHelplineResponse> helplines = new ArrayList<>();
    /** e.g. GOOGLE_PLACES */
    private String source;
    private String notice;
}
