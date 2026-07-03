package com.explorenext.booking.entity;

import com.explorenext.booking.enums.EarningStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "partner_earnings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PartnerEarning extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;
    @Column(nullable = false)
    private UUID bookingId;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal grossAmount;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal platformFee;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal netAmount;
    @Column(nullable = false)
    private String currency = "INR";
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EarningStatus status = EarningStatus.PENDING;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payout_id")
    private Payout payout;
    private String description;
}
