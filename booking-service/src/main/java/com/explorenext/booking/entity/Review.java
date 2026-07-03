package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reviews")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Review extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;
    @Column(nullable = false)
    private UUID userId;
    @Column(nullable = false)
    private int rating;
    private String title;
    @Column(columnDefinition = "TEXT")
    private String comment;
    private String guestName;
    private String guestEmail;
    @Column(columnDefinition = "TEXT")
    private String partnerReply;
    private Instant partnerRepliedAt;
}
