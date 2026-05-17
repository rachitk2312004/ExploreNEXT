package com.explorenext.social.entity;

import com.explorenext.social.enums.ReviewStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "verified_reviews")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerifiedReview extends BaseEntity {
    @Column(nullable = false)
    private UUID userId;
    @Column(nullable = false)
    private UUID placeId;
    @Column(nullable = false)
    private String placeName;
    @Column(nullable = false)
    private String placeSlug;
    private UUID bookingId;
    @Column(nullable = false)
    private int rating;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> mediaUrls;
    private String travelTips;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ReviewStatus status = ReviewStatus.PENDING;
    @Column(nullable = false)
    @Builder.Default
    private boolean verifiedTraveler = false;
    private UUID moderatedBy;
    private String rejectionReason;
}
