package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Guest review for an accommodation property. Polymorphic over property type
 * (HOTEL | HOSTEL | HOUSE) so all stays share one review surface.
 */
@Entity
@Table(name = "property_reviews",
        indexes = {
                @Index(name = "idx_property_reviews_property", columnList = "property_type,property_id,created_at"),
                @Index(name = "idx_property_reviews_user", columnList = "user_id")
        })
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PropertyReview extends BaseEntity {
    @Column(name = "property_type", nullable = false, length = 32)
    private String propertyType;
    @Column(name = "property_id", nullable = false)
    private UUID propertyId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;
    private UUID bookingId;
    private String guestName;
    /** Overall rating 1-5 */
    @Column(nullable = false)
    private int rating;

    // ── Optional multi-criteria sub-ratings (1-5) ──────────────────────────
    private Integer cleanliness;
    private Integer location;
    private Integer staff;
    private Integer facilities;
    private Integer value;

    @Column(columnDefinition = "TEXT")
    private String comment;

    /** Comma-separated photo URLs attached by the guest. */
    @Column(columnDefinition = "TEXT")
    private String photos;

    @Column(columnDefinition = "TEXT")
    private String partnerReply;

    private java.time.Instant partnerRepliedAt;
}
