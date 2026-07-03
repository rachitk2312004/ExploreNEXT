package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.PartnerModerationRequest;
import com.explorenext.booking.dto.request.PartnerRegisterRequest;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PartnerResponse;
import com.explorenext.booking.dto.response.PartnerStatusHistoryResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PartnerStatusHistory;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.enums.PartnerStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.PartnerRepository;
import com.explorenext.booking.repository.PartnerStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerService {
    private final PartnerRepository partnerRepository;
    private final PartnerStatusHistoryRepository historyRepository;
    private final BookingMapper mapper;
    private final NotificationService notificationService;
    private final AuthInternalClient authInternalClient;

    /** Statuses a partner may resubmit from (their application needs another look). */
    private static final Set<PartnerStatus> RESUBMITTABLE = Set.of(PartnerStatus.PENDING, PartnerStatus.REJECTED);

    @Transactional
    public PartnerResponse register(PartnerRegisterRequest req, UUID userId) {
        if (partnerRepository.existsByUserIdAndDeletedFalse(userId)) {
            throw new BookingException("Partner profile already exists", HttpStatus.CONFLICT);
        }
        Instant now = Instant.now();
        Partner partner = Partner.builder()
                .userId(userId)
                .businessName(req.getBusinessName())
                .partnerType(req.getPartnerType())
                .contactEmail(req.getContactEmail())
                .contactPhone(req.getContactPhone())
                .addressLine1(req.getAddressLine1())
                .city(req.getCity())
                .state(req.getState())
                .country(req.getCountry() != null ? req.getCountry() : "India")
                .postalCode(req.getPostalCode())
                .taxId(req.getTaxId())
                .panNumber(req.getPanNumber())
                .description(req.getDescription())
                .website(req.getWebsite())
                .latitude(req.getLatitude())
                .longitude(req.getLongitude())
                .mapsLink(req.getMapsLink())
                .status(PartnerStatus.PENDING)
                .termsAcceptedAt(now)
                .submittedAt(now)
                .build();
        Partner saved = partnerRepository.save(partner);
        recordHistory(saved, null, PartnerStatus.PENDING, "Application submitted", userId, "PARTNER");
        // Propagate the booking-service partner UUID to auth-service so JWTs can carry
        // bookingPartnerId + bookingPartnerStatus from the very first login after onboarding.
        authInternalClient.linkPartner(userId, saved.getId());
        return buildDetailResponse(saved);
    }

    /** Partner re-affirms their application after a rejection or a request for changes. */
    @Transactional
    public PartnerResponse resubmit(UUID userId) {
        Partner partner = partnerRepository.findByUserIdAndDeletedFalse(userId)
                .orElseThrow(() -> new BookingException("Partner profile not found", HttpStatus.NOT_FOUND));
        if (!RESUBMITTABLE.contains(partner.getStatus())) {
            throw new BookingException("Application cannot be resubmitted in its current state", HttpStatus.CONFLICT);
        }
        PartnerStatus from = partner.getStatus();
        partner.setStatus(PartnerStatus.PENDING);
        partner.setSubmittedAt(Instant.now());
        partner.setRejectionReason(null);
        partnerRepository.save(partner);
        recordHistory(partner, from, PartnerStatus.PENDING, "Resubmitted for review", userId, "PARTNER");
        authInternalClient.updatePartnerStatus(partner.getUserId(), "PENDING");
        return buildDetailResponse(partner);
    }

    public PartnerResponse getProfile(UUID userId) {
        Partner partner = partnerRepository.findByUserIdAndDeletedFalse(userId)
                .orElseThrow(() -> new BookingException("Partner profile not found", HttpStatus.NOT_FOUND));
        return buildDetailResponse(partner);
    }

    public Partner requireApprovedPartner(UUID userId) {
        Partner partner = partnerRepository.findByUserIdAndDeletedFalse(userId)
                .orElseThrow(() -> new BookingException("Partner profile not found", HttpStatus.NOT_FOUND));
        if (partner.getStatus() != PartnerStatus.APPROVED) {
            throw new BookingException("Partner account not approved", HttpStatus.FORBIDDEN);
        }
        return partner;
    }

    /** Partners may manage inventory while pending approval; only rejected/suspended are blocked. */
    public Partner requirePartnerForInventory(UUID userId) {
        Partner partner = partnerRepository.findByUserIdAndDeletedFalse(userId)
                .orElseThrow(() -> new BookingException("Partner profile not found", HttpStatus.NOT_FOUND));
        if (partner.getStatus() == PartnerStatus.REJECTED) {
            throw new BookingException("Partner account was rejected", HttpStatus.FORBIDDEN);
        }
        if (partner.getStatus() == PartnerStatus.SUSPENDED) {
            throw new BookingException("Partner account is suspended", HttpStatus.FORBIDDEN);
        }
        return partner;
    }

    @Transactional
    public PartnerResponse markUnderReview(UUID partnerId, UUID adminId) {
        Partner partner = findPartner(partnerId);
        if (partner.getStatus() != PartnerStatus.PENDING) {
            throw new BookingException("Only pending applications can be moved under review", HttpStatus.CONFLICT);
        }
        PartnerStatus from = partner.getStatus();
        partner.setStatus(PartnerStatus.UNDER_REVIEW);
        partnerRepository.save(partner);
        recordHistory(partner, from, PartnerStatus.UNDER_REVIEW, "Application under review", adminId, "ADMIN");
        notificationService.notifyPartner(partner.getUserId(), NotificationType.PARTNER_UNDER_REVIEW,
                "Application under review", "Our team is reviewing your partner application.", partnerId);
        authInternalClient.updatePartnerStatus(partner.getUserId(), "UNDER_REVIEW");
        return buildDetailResponse(partner);
    }

    /** Admin asks the partner to supply additional/corrected documents; application returns to the queue. */
    @Transactional
    public PartnerResponse requestDocuments(UUID partnerId, String note, UUID adminId) {
        Partner partner = findPartner(partnerId);
        if (partner.getStatus() == PartnerStatus.APPROVED || partner.getStatus() == PartnerStatus.SUSPENDED) {
            throw new BookingException("Cannot request documents for an approved or suspended partner", HttpStatus.CONFLICT);
        }
        PartnerStatus from = partner.getStatus();
        partner.setStatus(PartnerStatus.PENDING);
        partnerRepository.save(partner);
        recordHistory(partner, from, PartnerStatus.PENDING, note, adminId, "ADMIN");
        notificationService.notifyPartner(partner.getUserId(), NotificationType.PARTNER_DOCUMENTS_REQUESTED,
                "Additional documents required", note, partnerId);
        authInternalClient.updatePartnerStatus(partner.getUserId(), "PENDING");
        return buildDetailResponse(partner);
    }

    @Transactional
    public PartnerResponse approve(UUID partnerId, UUID adminId) {
        Partner partner = findPartner(partnerId);
        PartnerStatus from = partner.getStatus();
        partner.setStatus(PartnerStatus.APPROVED);
        partner.setApprovedAt(Instant.now());
        partner.setApprovedBy(adminId);
        partner.setRejectionReason(null);
        partnerRepository.save(partner);
        recordHistory(partner, from, PartnerStatus.APPROVED, "Application approved", adminId, "ADMIN");
        notificationService.notifyPartner(partner.getUserId(), NotificationType.PARTNER_APPROVED,
                "Partner approved", "Your partner account has been approved.", partnerId);
        // Activate the user account and propagate the booking partner linkage so the
        // auth JWT can carry partnerStatus + bookingPartnerId without a cross-service call.
        authInternalClient.activateUser(partner.getUserId(), partner.getId());
        return buildDetailResponse(partner);
    }

    @Transactional
    public PartnerResponse reject(UUID partnerId, PartnerModerationRequest req, UUID adminId) {
        Partner partner = findPartner(partnerId);
        PartnerStatus from = partner.getStatus();
        String reason = req.getRejectionReason() != null && !req.getRejectionReason().isBlank()
                ? req.getRejectionReason()
                : "Application not approved at this time.";
        partner.setStatus(PartnerStatus.REJECTED);
        partner.setRejectionReason(reason);
        partnerRepository.save(partner);
        recordHistory(partner, from, PartnerStatus.REJECTED, reason, adminId, "ADMIN");
        notificationService.notifyPartner(partner.getUserId(), NotificationType.PARTNER_REJECTED,
                "Partner rejected", reason, partnerId);
        // Sync rejected status to auth-service; user stays active (can log in to see rejection reason).
        authInternalClient.updatePartnerStatus(partner.getUserId(), "REJECTED");
        return buildDetailResponse(partner);
    }

    @Transactional
    public PartnerResponse suspend(UUID partnerId, UUID adminId) {
        Partner partner = findPartner(partnerId);
        PartnerStatus from = partner.getStatus();
        partner.setStatus(PartnerStatus.SUSPENDED);
        partnerRepository.save(partner);
        recordHistory(partner, from, PartnerStatus.SUSPENDED, "Partner suspended", adminId, "ADMIN");
        notificationService.notifyPartner(partner.getUserId(), NotificationType.PARTNER_SUSPENDED,
                "Partner suspended", "Your partner account has been suspended. Contact support for more information.", partnerId);
        // Deactivate the user account so they cannot log in (eventual consistency — failure is logged, not thrown)
        authInternalClient.deactivateUser(partner.getUserId());
        return buildDetailResponse(partner);
    }

    public List<PartnerStatusHistoryResponse> getStatusHistory(UUID partnerId) {
        findPartner(partnerId);
        return historyRepository.findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(partnerId).stream()
                .map(mapper::toStatusHistory)
                .toList();
    }

    public PageResponse<PartnerResponse> listPending(int page, int size) {
        return listByStatus(PartnerStatus.PENDING, page, size);
    }

    public PageResponse<PartnerResponse> listByStatus(PartnerStatus status, int page, int size) {
        var result = partnerRepository.findByStatusAndDeletedFalse(status,
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return PageResponse.from(result.map(mapper::toPartnerResponse));
    }

    private Partner findPartner(UUID id) {
        return partnerRepository.findById(id)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new BookingException("Partner not found", HttpStatus.NOT_FOUND));
    }

    private void recordHistory(Partner partner, PartnerStatus from, PartnerStatus to,
                               String note, UUID changedBy, String actorRole) {
        historyRepository.save(PartnerStatusHistory.builder()
                .partner(partner)
                .fromStatus(from)
                .toStatus(to)
                .note(note)
                .changedBy(changedBy)
                .actorRole(actorRole)
                .build());
    }

    /** Builds a full response including the status-history trail and latest note. */
    private PartnerResponse buildDetailResponse(Partner partner) {
        PartnerResponse response = mapper.toPartnerResponse(partner);
        List<PartnerStatusHistoryResponse> history =
                historyRepository.findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(partner.getId()).stream()
                        .map(mapper::toStatusHistory)
                        .toList();
        response.setStatusHistory(history);
        history.stream()
                .filter(h -> h.getNote() != null && !h.getNote().isBlank())
                .findFirst()
                .ifPresent(h -> response.setLatestNote(h.getNote()));
        return response;
    }
}
