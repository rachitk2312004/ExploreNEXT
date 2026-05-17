package com.explorenext.place.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "place_restrictions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PlaceRestriction extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false, unique = true)
    private Place place;
    private Integer minAge;
    private Integer maxAge;
    private String genderRestriction;
    private String accessibilityInfo;
    private Boolean petsAllowed;
}
