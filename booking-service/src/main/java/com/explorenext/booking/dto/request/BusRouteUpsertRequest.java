package com.explorenext.booking.dto.request;

import com.explorenext.booking.enums.RouteFrequency;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusRouteUpsertRequest {
    @Size(max = 255)
    private String name;
    @NotBlank @Size(max = 255)
    private String origin;
    @NotBlank @Size(max = 255)
    private String destination;
    private Double originLat;
    private Double originLng;
    private Double destinationLat;
    private Double destinationLng;
    private List<RouteStopRequest> intermediateStops;
    @DecimalMin("0.0")
    private BigDecimal distanceKm;
    @Min(0)
    private int durationMinutes;
    private RouteFrequency frequency;
    private Boolean active;
}
