package com.explorenext.booking.entity;

import com.explorenext.booking.enums.PlaceSuggestionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "place_suggestions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlaceSuggestion extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;
    @Column(nullable = false)
    private String name;
    private String address;
    @Column(nullable = false)
    private String city;
    private String state;
    @Column(columnDefinition = "TEXT")
    private String description;
    private BigDecimal estimatedPrice;
    private String contactNumber;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlaceSuggestionStatus status = PlaceSuggestionStatus.PENDING;
    @Column(columnDefinition = "TEXT")
    private String imageUrls;
}
