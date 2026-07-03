package com.explorenext.booking.finance.entity;

import com.explorenext.booking.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "partner_wallets", indexes = {
        @Index(name = "idx_partner_wallets_partner", columnList = "partner_id")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uq_partner_wallets_partner", columnNames = "partner_id")
})
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PartnerWallet extends BaseEntity {
    @Column(name = "partner_id", nullable = false, unique = true)
    private UUID partnerId;

    @Column(nullable = false, length = 8)
    private String currency = "INR";

    @Column(name = "pending_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal pendingBalance = BigDecimal.ZERO;

    @Column(name = "available_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal availableBalance = BigDecimal.ZERO;

    @Column(name = "withdrawable_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal withdrawableBalance = BigDecimal.ZERO;
}
