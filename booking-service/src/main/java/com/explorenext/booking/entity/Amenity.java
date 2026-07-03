package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

/** Master list of selectable amenities, grouped by category for the UI. */
@Entity
@Table(name = "amenities",
        uniqueConstraints = @UniqueConstraint(name = "uq_amenities_key", columnNames = "amenity_key"))
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Amenity extends BaseEntity {
    /** Stable key stored in property amenity lists, e.g. "WIFI". */
    @Column(name = "amenity_key", nullable = false, length = 64)
    private String key;
    @Column(nullable = false)
    private String label;
    /** Grouping such as PROPERTY, ROOM, SAFETY. */
    private String category;
    private String icon;
    @Column(nullable = false)
    private boolean active = true;
}
