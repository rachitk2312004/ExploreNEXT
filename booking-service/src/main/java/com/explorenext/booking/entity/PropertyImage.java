package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Polymorphic image for any accommodation owner (hotel, hotel room, hostel,
 * house). Owner is identified by {@code ownerType} + {@code ownerId} so a single
 * table serves all property types with ordering + thumbnail selection.
 */
@Entity
@Table(name = "property_images",
        indexes = @Index(name = "idx_property_images_owner", columnList = "owner_type,owner_id,sort_order"))
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PropertyImage extends BaseEntity {
    /** HOTEL | HOTEL_ROOM | HOSTEL | HOUSE */
    @Column(name = "owner_type", nullable = false, length = 32)
    private String ownerType;
    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String url;
    private String publicId;
    @Column(nullable = false)
    private int sortOrder = 0;
    @Column(nullable = false)
    private boolean thumbnail = false;
}
