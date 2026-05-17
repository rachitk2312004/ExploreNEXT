package com.explorenext.trip.entity;

import com.explorenext.trip.enums.TransportType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "trip_routes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = "trip")
@ToString(exclude = "trip")
public class TripRoute extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;
    @Column(name = "day_number")
    private Integer dayNumber;
    @Column(name = "from_lat", nullable = false)
    private Double fromLat;
    @Column(name = "from_lng", nullable = false)
    private Double fromLng;
    @Column(name = "to_lat", nullable = false)
    private Double toLat;
    @Column(name = "to_lng", nullable = false)
    private Double toLng;
    @Column(name = "distance_km", nullable = false, precision = 10, scale = 2)
    private BigDecimal distanceKm;
    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;
    @Column(columnDefinition = "TEXT")
    private String polyline;
    @Enumerated(EnumType.STRING)
    @Column(name = "transport_type")
    private TransportType transportType;
}
