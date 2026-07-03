package com.explorenext.booking.entity;

import com.explorenext.booking.enums.HostelGenderPolicy;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "hostel_dorms", indexes = {
        @Index(name = "idx_hostel_dorms_hostel", columnList = "hostel_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HostelDorm extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hostel_id", nullable = false)
    private Hostel hostel;

    @Column(nullable = false)
    private String name;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HostelGenderPolicy genderPolicy = HostelGenderPolicy.MIXED;
    /** Number of beds in this dorm (denormalised; authoritative source is hostel_beds). */
    @Column(nullable = false)
    private int capacity;
    /** Nightly price per bed. */
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal pricePerBed;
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
    /** Comma-separated amenity keys for the dorm. */
    @Column(columnDefinition = "TEXT")
    private String amenities;
    @Column(nullable = false)
    private boolean active = true;
    @Column(nullable = false)
    private boolean visible = true;

    @OneToMany(mappedBy = "dorm", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<HostelBed> beds = new ArrayList<>();
}
