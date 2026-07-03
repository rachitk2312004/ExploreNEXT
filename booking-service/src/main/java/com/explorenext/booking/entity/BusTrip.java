package com.explorenext.booking.entity;

import com.explorenext.booking.enums.BusTripStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bus_trips", indexes = {
        @Index(name = "idx_bus_trips_route", columnList = "route_id,departure_at"),
        @Index(name = "idx_bus_trips_operator", columnList = "operator_id,departure_at"),
        @Index(name = "idx_bus_trips_bus_time", columnList = "bus_id,departure_at"),
        @Index(name = "idx_bus_trips_departure", columnList = "departure_at")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusTrip extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private BusRoute route;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bus_id", nullable = false)
    private Bus bus;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private BusOperator operator;

    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Column(name = "departure_at", nullable = false)
    private Instant departureAt;
    @Column(name = "arrival_at", nullable = false)
    private Instant arrivalAt;

    @Column(name = "base_fare", nullable = false, precision = 14, scale = 2)
    private BigDecimal baseFare = BigDecimal.ZERO;
    @Column(name = "sleeper_fare", precision = 14, scale = 2)
    private BigDecimal sleeperFare;
    @Column(name = "seater_fare", precision = 14, scale = 2)
    private BigDecimal seaterFare;

    @Column(name = "total_seats", nullable = false)
    private int totalSeats;
    @Column(name = "available_seats", nullable = false)
    private int availableSeats;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BusTripStatus status = BusTripStatus.SCHEDULED;

    @Column(name = "recurring_group_id")
    private UUID recurringGroupId;
    /** JSON: {daysOfWeek:[1-7], departureTime:"HH:mm", untilDate:"yyyy-MM-dd"} */
    @Column(name = "recurring_rule", columnDefinition = "TEXT")
    private String recurringRule;
    @Column(name = "cancelled_at")
    private Instant cancelledAt;
}
