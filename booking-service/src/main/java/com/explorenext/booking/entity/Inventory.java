package com.explorenext.booking.entity;

import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.enums.InventoryType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "inventories")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Inventory extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false, unique = true)
    private String slug;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InventoryType inventoryType;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InventoryStatus status = InventoryStatus.DRAFT;
    @Column(nullable = false)
    private String city;
    private String state;
    @Column(nullable = false)
    private String country = "India";
    private String address;
    private Double latitude;
    private Double longitude;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal basePrice;
    @Column(nullable = false)
    private String currency = "INR";
    @Column(nullable = false)
    private int capacity = 1;
    @Version
    @Column(nullable = false)
    private Long version = 0L;
    @Column(columnDefinition = "TEXT")
    private String amenities;
    @Column(columnDefinition = "TEXT")
    private String rules;

    @OneToMany(mappedBy = "inventory", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    @Builder.Default
    private List<InventoryMedia> media = new ArrayList<>();

    @OneToMany(mappedBy = "inventory", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<InventoryAvailability> availabilitySlots = new ArrayList<>();
}
