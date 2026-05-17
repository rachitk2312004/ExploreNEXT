package com.explorenext.trip.entity;

import com.explorenext.trip.enums.BudgetType;
import com.explorenext.trip.enums.TripStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "trips")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = {
        "preferenceSlugs", "destination", "members", "transport",
        "itineraryDays", "routes", "budgetEstimation", "weatherForecasts"
})
@ToString(exclude = {
        "preferenceSlugs", "destination", "members", "transport",
        "itineraryDays", "routes", "budgetEstimation", "weatherForecasts"
})
public class Trip extends BaseEntity {
    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;
    private String title;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TripStatus status = TripStatus.DRAFT;
    @Column(name = "destination_city", nullable = false)
    private String destinationCity;
    @Column(name = "destination_district")
    private String destinationDistrict;
    @Column(name = "destination_state")
    private String destinationState;
    @Column(name = "destination_country", nullable = false)
    @Builder.Default
    private String destinationCountry = "India";
    @Column(name = "destination_lat")
    private Double destinationLat;
    @Column(name = "destination_lng")
    private Double destinationLng;
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;
    @Column(name = "start_time")
    private LocalTime startTime;
    @Column(name = "budget_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal budgetAmount;
    @Enumerated(EnumType.STRING)
    @Column(name = "budget_type", nullable = false)
    @Builder.Default
    private BudgetType budgetType = BudgetType.MEDIUM;
    @Column(name = "member_count", nullable = false)
    @Builder.Default
    private int memberCount = 1;
    @Column(name = "total_estimated_cost", precision = 14, scale = 2)
    private BigDecimal totalEstimatedCost;
    @Column(name = "budget_remaining", precision = 14, scale = 2)
    private BigDecimal budgetRemaining;
    @Column(name = "within_budget")
    private Boolean withinBudget;
    @Column(name = "total_distance_km", precision = 10, scale = 2)
    private BigDecimal totalDistanceKm;
    @Column(name = "share_token", unique = true)
    private String shareToken;
    @Column(name = "duplicated_from_trip_id")
    private UUID duplicatedFromTripId;

    @ElementCollection
    @CollectionTable(name = "trip_preferences", joinColumns = @JoinColumn(name = "trip_id"))
    @Column(name = "preference_slug")
    @Builder.Default
    private Set<String> preferenceSlugs = new HashSet<>();

    @OneToOne(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    private TripDestination destination;
    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<TripMember> members = new HashSet<>();
    @OneToOne(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    private TripTransport transport;
    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayNumber ASC")
    @Builder.Default
    private Set<ItineraryDay> itineraryDays = new HashSet<>();
    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<TripRoute> routes = new HashSet<>();
    @OneToOne(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    private BudgetEstimation budgetEstimation;
    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<TripWeather> weatherForecasts = new HashSet<>();
}
