package com.explorenext.auth.mapper;

import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.RoleName;
import com.explorenext.auth.enums.SubscriptionType;
import com.explorenext.auth.subscription.SubscriptionLifecycleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class UserMapper {

    private final SubscriptionLifecycleService lifecycleService;

    public UserResponse toResponse(User user) {
        UserResponse.ProfileResponse profile = null;
        if (user.getUserProfile() != null) {
            var p = user.getUserProfile();
            profile = UserResponse.ProfileResponse.builder()
                    .dateOfBirth(p.getDateOfBirth())
                    .gender(p.getGender() != null ? p.getGender().name() : null)
                    .nationality(p.getNationality())
                    .profilePictureUrl(p.getProfilePictureUrl())
                    .identityVerified(p.isIdentityVerified())
                    .interests(p.getInterests() == null
                            ? java.util.Set.of()
                            : p.getInterests().stream().map(Enum::name).collect(Collectors.toSet()))
                    .build();
        }

        UserResponse.PartnerSummaryResponse partner = null;
        if (user.getPartnerProfile() != null) {
            var pp = user.getPartnerProfile();
            partner = UserResponse.PartnerSummaryResponse.builder()
                    .businessName(pp.getBusinessName())
                    .businessType(pp.getBusinessType())
                    .status(pp.getStatus())
                    .build();
        }

        SubscriptionType subType = SubscriptionType.FREE;
        boolean subActive = false;
        if (user.getSubscription() != null) {
            subType = user.getSubscription().getType();
            subActive = lifecycleService.isPremiumEntitled(user.getSubscription());
        }

        return UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .countryCode(user.getCountryCode())
                .emailVerified(user.isEmailVerified())
                .profileCompleted(user.isProfileCompleted())
                .authProvider(user.getAuthProvider())
                .profileImageUrl(user.getProfileImageUrl())
                .requiresPhoneNumber(user.getPhoneNumber() == null || user.getPhoneNumber().isBlank())
                .roles(user.getUserRoles().stream()
                        .map(ur -> ur.getRole().getName())
                        .collect(Collectors.toSet()))
                .subscriptionType(subType)
                .subscriptionActive(subActive)
                .profile(profile)
                .partner(partner)
                .bookingPartnerId(user.getBookingPartnerId())
                .bookingPartnerStatus(user.getBookingPartnerStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
