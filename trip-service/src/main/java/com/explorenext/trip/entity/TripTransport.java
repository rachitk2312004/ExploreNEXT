package com.explorenext.trip.entity;

import com.explorenext.trip.enums.TransportType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "trip_transport")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = "trip")
@ToString(exclude = "trip")
public class TripTransport extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false, unique = true)
    private Trip trip;
    @Enumerated(EnumType.STRING)
    @Column(name = "transport_type", nullable = false)
    private TransportType transportType;
    @Column(nullable = false)
    @Builder.Default
    private boolean preferred = true;
    @Column(name = "estimated_cost", precision = 12, scale = 2)
    private BigDecimal estimatedCost;
    @Column(name = "estimated_duration_minutes")
    private Integer estimatedDurationMinutes;
    @Column(name = "comfort_level")
    private String comfortLevel;
    @Column(name = "fuel_cost_per_km", precision = 8, scale = 2)
    private BigDecimal fuelCostPerKm;
    @Column(name = "toll_estimate", precision = 12, scale = 2)
    private BigDecimal tollEstimate;
    @Column(name = "parking_estimate", precision = 12, scale = 2)
    private BigDecimal parkingEstimate;
    @Column(name = "personal_vehicle_plate")
    private String personalVehiclePlate;
    @Column(name = "comparison_json", columnDefinition = "TEXT")
    private String comparisonJson;
}
