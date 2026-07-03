package com.explorenext.booking.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "partner_settings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PartnerSettings extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_id", nullable = false, unique = true)
    private Partner partner;
    private String gstNumber;
    private String bankAccountName;
    private String bankAccountNumber;
    private String bankIfsc;
    private String bankName;
    private String upiId;
    private String profileImageUrl;
    private String profileImagePublicId;
    @Column(nullable = false)
    private boolean notifyBookings = true;
    @Column(nullable = false)
    private boolean notifyReviews = true;
    @Column(nullable = false)
    private boolean notifyPayouts = true;
    @Column(nullable = false)
    private boolean notifyMarketing = false;
    /** When false, hotel room bookings stay PENDING until the partner confirms. */
    @Column(nullable = false)
    private boolean autoConfirmBookings = true;
}
