package com.explorenext.booking.entity;

import com.explorenext.booking.enums.HostelRoomType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "hostel_private_rooms", indexes = {
        @Index(name = "idx_hostel_private_rooms_hostel", columnList = "hostel_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelPrivateRoom extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hostel_id", nullable = false)
    private Hostel hostel;

    @Column(nullable = false)
    private String name;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HostelRoomType roomType = HostelRoomType.DOUBLE;
    @Column(nullable = false)
    private int maxGuests = 2;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal basePrice;
    @Column(precision = 14, scale = 2)
    private BigDecimal weekendPrice;
    @Column(precision = 14, scale = 2)
    private BigDecimal seasonalPrice;
    @Column(precision = 5, scale = 2)
    private BigDecimal discountPercent = BigDecimal.ZERO;
    @Column(nullable = false, length = 8)
    private String currency = "INR";
    @Column(nullable = false)
    private int minStayNights = 1;
    private Integer maxStayNights;
    /** Comma-separated amenity keys. */
    @Column(columnDefinition = "TEXT")
    private String amenities;
    @Column(nullable = false)
    private int quantity = 1;
    @Column(nullable = false)
    private int availableQuantity = 1;
    @Column(nullable = false)
    private boolean active = true;
    @Column(nullable = false)
    private boolean visible = true;
}
