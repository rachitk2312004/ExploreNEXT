package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;

/** Distance/time estimate plus the provider that produced it. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RouteEstimateResponse {
    private BigDecimal distanceKm;
    private int durationMinutes;
    private String provider;
}
