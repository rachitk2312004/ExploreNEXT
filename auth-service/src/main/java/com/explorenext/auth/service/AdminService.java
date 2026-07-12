package com.explorenext.auth.service;

import com.explorenext.auth.dto.request.PartnerApprovalRequest;
import com.explorenext.auth.dto.request.SubscriptionUpdateRequest;
import com.explorenext.auth.dto.response.UserResponse;
import com.explorenext.auth.entity.PartnerProfile;
import com.explorenext.auth.entity.User;
import com.explorenext.auth.enums.PartnerStatus;
import com.explorenext.auth.exception.AuthException;
import com.explorenext.auth.exception.ErrorCode;
import com.explorenext.auth.mapper.UserMapper;
import com.explorenext.auth.repository.PartnerProfileRepository;
import com.explorenext.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AdminService {

    private final PartnerProfileRepository partnerProfileRepository;
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final SubscriptionService subscriptionService;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    public AdminService(
            PartnerProfileRepository partnerProfileRepository,
            UserRepository userRepository,
            UserMapper userMapper,
            SubscriptionService subscriptionService,
            PasswordEncoder passwordEncoder,
            @Lazy AuthService authService) {
        this.partnerProfileRepository = partnerProfileRepository;
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.subscriptionService = subscriptionService;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public Page<PartnerProfile> listPendingPartners(Pageable pageable) {
        return partnerProfileRepository.findByStatusAndDeletedFalse(PartnerStatus.PENDING, pageable);
    }

    @Transactional
    public UserResponse approvePartner(UUID partnerProfileId, PartnerApprovalRequest request, UUID adminId) {
        PartnerProfile partner = partnerProfileRepository.findByIdAndDeletedFalse(partnerProfileId)
                .orElseThrow(() -> new AuthException("Partner not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));

        if (request.isApproved()) {
            partner.setStatus(PartnerStatus.APPROVED);
            partner.setRejectionReason(null);
            partner.getUser().setActive(true);
        } else {
            partner.setStatus(PartnerStatus.REJECTED);
            partner.setRejectionReason(request.getRejectionReason());
        }
        partner.setApprovedByAdminId(adminId);
        partnerProfileRepository.save(partner);
        return userMapper.toResponse(partner.getUser());
    }

    @Transactional
    public UserResponse suspendUser(UUID userId, boolean suspend) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        user.setActive(!suspend);
        if (user.getPartnerProfile() != null && suspend) {
            user.getPartnerProfile().setStatus(PartnerStatus.SUSPENDED);
        }
        userRepository.save(user);
        if (suspend) {
            authService.logoutAllDevices(userId);
        }
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse manageUserSubscription(UUID userId, SubscriptionUpdateRequest request) {
        return subscriptionService.updateSubscription(userId, request);
    }

    /**
     * Called by booking-service immediately after a partner profile is created (status=PENDING).
     * Stores bookingPartnerId on the user row without changing user.active so the JWT can
     * carry the link on first login after onboarding.
     */
    @Transactional
    public void linkBookingPartner(UUID userId, UUID bookingPartnerId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        user.setBookingPartnerId(bookingPartnerId);
        user.setBookingPartnerStatus(PartnerStatus.PENDING);
        userRepository.save(user);
    }

    /**
     * Updates only the denormalised bookingPartnerStatus on the user row.
     * Does NOT change user.active — caller is responsible for calling activateUser/deactivateUser
     * when the status change requires a login state change (e.g. REJECTED does not deactivate).
     */
    @Transactional
    public void updateBookingPartnerStatus(UUID userId, PartnerStatus status) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        user.setBookingPartnerStatus(status);
        userRepository.save(user);
    }

    /**
     * Called by booking-service after a partner is approved.
     * Sets user.active=true and stores the booking-service partner linkage so the
     * JWT can carry partnerStatus + bookingPartnerId without a cross-service call.
     *
     * @param bookingPartnerId booking-service Partner UUID; may be null for legacy callers
     */
    @Transactional
    public void activateUser(UUID userId, UUID bookingPartnerId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        user.setActive(true);
        if (bookingPartnerId != null) {
            user.setBookingPartnerId(bookingPartnerId);
            user.setBookingPartnerStatus(PartnerStatus.APPROVED);
        }
        userRepository.save(user);
    }

    /**
     * Called by booking-service after a partner is suspended.
     * Sets user.active=false and updates denormalised partner status.
     */
    @Transactional
    public void deactivateUser(UUID userId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        user.setActive(false);
        if (user.getBookingPartnerId() != null) {
            user.setBookingPartnerStatus(PartnerStatus.SUSPENDED);
        }
        userRepository.save(user);
        authService.logoutAllDevices(userId);
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, String> getUserSummary(UUID userId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        return java.util.Map.of(
                "fullName", user.getFullName(),
                "email", user.getEmail()
        );
    }

    @Transactional
    public void updateFullName(UUID userId, String fullName) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        user.setFullName(fullName);
        userRepository.save(user);
    }

    @Transactional
    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new AuthException("User not found", ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new AuthException("Current password is incorrect", ErrorCode.BAD_REQUEST, HttpStatus.BAD_REQUEST);
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}
