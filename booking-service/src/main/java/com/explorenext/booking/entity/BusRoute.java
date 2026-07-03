package com.explorenext.booking.entity;

import com.explorenext.booking.enums.RouteFrequency;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "bus_routes", indexes = {
        @Index(name = "idx_bus_routes_operator", columnList = "operator_id"),
        @Index(name = "idx_bus_routes_origin_dest", columnList = "origin,destination")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusRoute extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private BusOperator operator;

    private String name;
    @Column(nullable = false)
    private String origin;
    @Column(nullable = false)
    private String destination;
    @Column(name = "origin_lat")
    private Double originLat;
    @Column(name = "origin_lng")
    private Double originLng;
    @Column(name = "destination_lat")
    private Double destinationLat;
    @Column(name = "destination_lng")
    private Double destinationLng;
    /** JSON array of {name, lat, lng} stops. */
    @Column(name = "intermediate_stops", columnDefinition = "TEXT")
    private String intermediateStops;

    @Column(name = "distance_km", nullable = false, precision = 10, scale = 2)
    private BigDecimal distanceKm = BigDecimal.ZERO;
    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RouteFrequency frequency = RouteFrequency.DAILY;
    @Column(nullable = false)
    private boolean active = true;
}
