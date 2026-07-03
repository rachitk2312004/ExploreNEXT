package com.explorenext.booking.entity;

import com.explorenext.booking.enums.SeatClass;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bus_booking_seats", indexes = {
        @Index(name = "idx_bus_booking_seats_booking", columnList = "booking_id")
}, uniqueConstraints = @UniqueConstraint(name = "uq_bus_trip_seat", columnNames = {"trip_id", "seat_number"}))
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusBookingSeat {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private BusBooking booking;

    @Column(name = "trip_id", nullable = false)
    private UUID tripId;

    @Column(name = "seat_number", nullable = false, length = 16)
    private String seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "seat_class")
    private SeatClass seatClass;

    private String passengerName;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
