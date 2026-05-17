package com.explorenext.place.entity;

import com.explorenext.place.enums.PlaceSource;
import com.explorenext.place.enums.PlaceStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "places")
@Data
@NoArgsConstructor @AllArgsConstructor @Builder
public class Place extends BaseEntity {
    @Column(nullable = false)
    private String name;
    @Column(nullable = false, unique = true)
    private String slug;
    private String shortDescription;
    @Column(columnDefinition = "TEXT")
    private String fullDescription;
    private String address;
    private String landmark;
    @Column(nullable = false)
    private String city;
    private String district;
    private String state;
    @Column(nullable = false)
    private String country = "India";
    private String postalCode;
    @Column(nullable = false)
    private Double latitude;
    @Column(nullable = false)
    private Double longitude;
    private String googleMapsLink;
    private String websiteUrl;
    private String contactNumber;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlaceStatus status = PlaceStatus.PENDING;
    @Column(nullable = false)
    private boolean verified = false;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlaceSource source = PlaceSource.ADMIN;
    private UUID submittedByUserId;
    private String rejectionReason;
    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal averageRating = BigDecimal.ZERO;
    @Column(nullable = false)
    private int totalReviews = 0;
    @Column(name = "rating_1", nullable = false)
    private int rating1;
    @Column(name = "rating_2", nullable = false)
    private int rating2;
    @Column(name = "rating_3", nullable = false)
    private int rating3;
    @Column(name = "rating_4", nullable = false)
    private int rating4;
    @Column(name = "rating_5", nullable = false)
    private int rating5;
    private Integer adventureLevel;
    @Column(nullable = false)
    private boolean familyFriendly = true;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "place_categories",
            joinColumns = @JoinColumn(name = "place_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id"))
    @Builder.Default
    private Set<Category> categories = new HashSet<>();

    @OneToMany(mappedBy = "place", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    @Builder.Default
    private Set<PlaceMedia> media = new HashSet<>();

    @OneToOne(mappedBy = "place", cascade = CascadeType.ALL, orphanRemoval = true)
    private PlaceTiming timing;
    @OneToOne(mappedBy = "place", cascade = CascadeType.ALL, orphanRemoval = true)
    private PlaceTicket ticket;
    @OneToOne(mappedBy = "place", cascade = CascadeType.ALL, orphanRemoval = true)
    private PlaceRestriction restriction;
}
