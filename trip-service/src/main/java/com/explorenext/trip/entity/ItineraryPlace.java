package com.explorenext.trip.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "itinerary_places")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = "itineraryDay")
@ToString(exclude = "itineraryDay")
public class ItineraryPlace extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "itinerary_day_id", nullable = false)
    private ItineraryDay itineraryDay;
    @Column(name = "external_place_id")
    private UUID externalPlaceId;
    @Column(name = "place_name", nullable = false)
    private String placeName;
    @Column(name = "place_slug")
    private String placeSlug;
    @Column(nullable = false)
    private Double latitude;
    @Column(nullable = false)
    private Double longitude;
    @Column(name = "sequence_order", nullable = false)
    private int sequenceOrder;
    @Column(name = "arrival_time")
    private LocalTime arrivalTime;
    @Column(name = "departure_time")
    private LocalTime departureTime;
    @Column(name = "visit_duration_minutes")
    private Integer visitDurationMinutes;
    @Column(name = "distance_from_prev_km", precision = 8, scale = 2)
    private BigDecimal distanceFromPrevKm;
    @Column(name = "entry_fee", precision = 10, scale = 2)
    private BigDecimal entryFee;
    @Column(name = "category_slug")
    private String categorySlug;
    @Column(name = "open_at_visit")
    private Boolean openAtVisit;
}
