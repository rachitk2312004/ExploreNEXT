package com.explorenext.auth.dto.response;

import com.explorenext.auth.enums.AuthProvider;
import com.explorenext.auth.enums.PartnerStatus;
import com.explorenext.auth.enums.PartnerType;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.enums.SubscriptionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private UUID id;
    private String fullName;
    private String email;
    private String phoneNumber;
    private String countryCode;
    private boolean emailVerified;
    private boolean profileCompleted;
    private AuthProvider authProvider;
    private String profileImageUrl;
    private boolean requiresPhoneNumber;
    private Set<RoleName> roles;
    private SubscriptionType subscriptionType;
    private boolean subscriptionActive;
    private ProfileResponse profile;
    private PartnerSummaryResponse partner;
    /** Booking-service Partner UUID. Null until the partner onboarding is approved. */
    private UUID bookingPartnerId;
    /** Denormalised partner status from booking-service (PENDING / APPROVED / REJECTED / SUSPENDED). */
    private PartnerStatus bookingPartnerStatus;
    private Instant createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProfileResponse {
        private LocalDate dateOfBirth;
        private String gender;
        private String nationality;
        private String profilePictureUrl;
        private boolean identityVerified;
        private Set<String> interests;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PartnerSummaryResponse {
        private String businessName;
        private PartnerType businessType;
        private PartnerStatus status;
    }
}
