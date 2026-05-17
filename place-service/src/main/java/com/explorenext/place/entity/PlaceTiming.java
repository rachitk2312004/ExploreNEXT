package com.explorenext.place.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalTime;

@Entity
@Table(name = "place_timings")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PlaceTiming extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false, unique = true)
    private Place place;
    private LocalTime openingTime;
    private LocalTime closingTime;
    private String closedDays;
    private String seasonalAvailability;
    private String bestVisitTime;
    private String recommendedDuration;
}
