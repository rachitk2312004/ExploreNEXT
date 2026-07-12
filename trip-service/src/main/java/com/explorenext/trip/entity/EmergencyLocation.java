package com.explorenext.trip.entity;

import com.explorenext.trip.enums.EmergencyLocationType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "emergency_locations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmergencyLocation extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id")
    private Trip trip;
    @Column(name = "cache_key")
    private String cacheKey;
    @Column(nullable = false)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(name = "location_type", nullable = false)
    private EmergencyLocationType locationType;
    @Column(nullable = false)
    private Double latitude;
    @Column(nullable = false)
    private Double longitude;
    @Column(name = "distance_km", precision = 8, scale = 2)
    private BigDecimal distanceKm;
    private String phone;
    @Column(columnDefinition = "TEXT")
    private String address;
    @Column(name = "provider_place_id")
    private String providerPlaceId;
    /** GOOGLE_PLACES — never MOCK in persisted emergency rows. */
    @Column(length = 40)
    private String source;
}
