package com.explorenext.booking.platform.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Marks any platform listing as featured (promoted) with an optional expiry and
 * a sort priority. Reused by search ranking across all verticals.
 */
@Entity
@Table(name = "featured_listings", indexes = {
        @Index(name = "idx_featured_entity", columnList = "entity_type,entity_id"),
        @Index(name = "idx_featured_active", columnList = "entity_type,featured")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uq_featured_entity", columnNames = {"entity_type", "entity_id"})
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeaturedListing extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 16)
    private PlatformEntityType entityType;

    @Column(name = "entity_id", nullable = false)
    private UUID entityId;

    @Column(nullable = false)
    private boolean featured = true;

    @Column(name = "featured_until")
    private Instant featuredUntil;

    /** Higher priority surfaces earlier in featured ordering. */
    @Column(nullable = false)
    private int priority = 0;

    public boolean isActiveNow() {
        return featured && !isDeleted() && (featuredUntil == null || featuredUntil.isAfter(Instant.now()));
    }
}
