package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.RouteFrequency;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BusRouteResponse {
    private UUID id;
    private UUID operatorId;
    private String name;
    private String origin;
    private String destination;
    private Double originLat;
    private Double originLng;
    private Double destinationLat;
    private Double destinationLng;
    private List<RouteStopResponse> intermediateStops;
    private BigDecimal distanceKm;
    private int durationMinutes;
    private RouteFrequency frequency;
    private boolean active;
    private Instant createdAt;
}
