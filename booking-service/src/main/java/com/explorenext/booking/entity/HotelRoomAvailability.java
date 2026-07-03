package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Per-room, per-date availability override. When no row exists for a date,
 * the room's base availableQuantity applies. A row lets the partner block
 * dates (maintenance) or adjust the open count.
 */
@Entity
@Table(name = "hotel_availability",
        uniqueConstraints = @UniqueConstraint(name = "uq_hotel_avail_room_date", columnNames = {"room_id", "date"}),
        indexes = @Index(name = "idx_hotel_avail_room_date", columnList = "room_id,date"))
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelRoomAvailability extends BaseEntity {
    @Column(name = "room_id", nullable = false)
    private UUID roomId;
    @Column(nullable = false)
    private LocalDate date;
    /** Open units for this date (after maintenance blocks). */
    @Column(nullable = false)
    private int availableUnits;
    @Column(nullable = false)
    private boolean blocked = false;
    private String note;
}
