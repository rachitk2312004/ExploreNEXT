package com.explorenext.booking.entity;

import com.explorenext.booking.enums.PartnerStatus;
import com.explorenext.booking.enums.PartnerType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "partners")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Partner extends BaseEntity {
    @Column(nullable = false)
    private UUID userId;
    @Column(nullable = false)
    private String businessName;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PartnerType partnerType;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PartnerStatus status = PartnerStatus.PENDING;
    @Column(nullable = false)
    private String contactEmail;
    private String contactPhone;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    @Column(nullable = false)
    private String country = "India";
    private String postalCode;
    private String taxId;
    private String rejectionReason;
    private Instant approvedAt;
    private UUID approvedBy;

    @OneToMany(mappedBy = "partner", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PartnerDocument> documents = new ArrayList<>();

    @OneToMany(mappedBy = "partner", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Inventory> inventories = new ArrayList<>();
}
