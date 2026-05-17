package com.explorenext.place.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_place_visits")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserPlaceVisit extends BaseEntity {
    @Column(nullable = false)
    private UUID userId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;
    @Column(nullable = false)
    private Instant visitedAt;
    private String bookingReference;
}
