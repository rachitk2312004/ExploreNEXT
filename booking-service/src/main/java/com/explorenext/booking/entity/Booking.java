package com.explorenext.booking.entity;

import com.explorenext.booking.enums.BookingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "bookings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking extends BaseEntity {
    @Column(nullable = false)
    private UUID userId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.PENDING;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;
    @Column(nullable = false)
    private String currency = "INR";
    @Column(nullable = false)
    private Instant checkIn;
    @Column(nullable = false)
    private Instant checkOut;
    @Column(nullable = false)
    private int guestCount = 1;
    private String notes;
    private String lockKey;
    private Instant confirmedAt;
    private Instant cancelledAt;
    private String cancellationReason;
    private Instant checkedInAt;
    private Instant checkedOutAt;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BookingItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Payment> payments = new ArrayList<>();
}
