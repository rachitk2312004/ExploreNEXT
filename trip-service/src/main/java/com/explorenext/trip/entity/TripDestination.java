package com.explorenext.trip.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "trip_destinations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, exclude = "trip")
@ToString(exclude = "trip")
public class TripDestination extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id", nullable = false, unique = true)
    private Trip trip;
    @Column(nullable = false)
    private String city;
    private String district;
    private String state;
    @Column(nullable = false)
    @Builder.Default
    private String country = "India";
    private Double latitude;
    private Double longitude;
}
