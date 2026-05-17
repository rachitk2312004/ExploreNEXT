package com.explorenext.trip.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "itinerary_days", uniqueConstraints = @UniqueConstraint(columnNames = {"trip_id", "day_number"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = {"trip", "places"})
@ToString(exclude = {"trip", "places"})
public class ItineraryDay extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;
    @Column(name = "day_number", nullable = false)
    private int dayNumber;
    @Column(name = "plan_date")
    private LocalDate planDate;
    private String title;
    @Column(name = "total_distance_km", precision = 10, scale = 2)
    private BigDecimal totalDistanceKm;
    @OneToMany(mappedBy = "itineraryDay", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequenceOrder ASC")
    @Builder.Default
    private Set<ItineraryPlace> places = new HashSet<>();
}
