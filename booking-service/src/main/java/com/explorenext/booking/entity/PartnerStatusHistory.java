package com.explorenext.booking.entity;

import com.explorenext.booking.enums.PartnerStatus;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Immutable audit trail of partner onboarding status transitions.
 * Doubles as the approval-notes store: each transition can carry a note
 * (rejection reason, requested documents, admin remark, etc.).
 */
@Entity
@Table(name = "partner_status_history")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PartnerStatusHistory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner partner;

    @Enumerated(EnumType.STRING)
    private PartnerStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PartnerStatus toStatus;

    @Column(columnDefinition = "text")
    private String note;

    /** User who triggered the change: the partner (self) or an admin. */
    private UUID changedBy;

    /** PARTNER or ADMIN — who acted. */
    private String actorRole;
}
