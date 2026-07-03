package com.explorenext.booking.platform.entity;

import com.explorenext.booking.entity.BaseEntity;
import com.explorenext.booking.platform.enums.ModerationAction;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Immutable audit record of a moderation transition for any platform entity.
 * Reused by every vertical (hotel, hostel, taxi, …).
 */
@Entity
@Table(name = "moderation_history", indexes = {
        @Index(name = "idx_moderation_entity", columnList = "entity_type,entity_id,created_at")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ModerationHistory extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 16)
    private PlatformEntityType entityType;

    @Column(name = "entity_id", nullable = false)
    private UUID entityId;

    @Column(name = "previous_status", length = 32)
    private String previousStatus;

    @Column(name = "new_status", length = 32)
    private String newStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ModerationAction action;

    /** User id of the actor (admin or partner) who performed the action. */
    @Column(name = "performed_by")
    private UUID performedBy;

    @Column(columnDefinition = "TEXT")
    private String note;
}
