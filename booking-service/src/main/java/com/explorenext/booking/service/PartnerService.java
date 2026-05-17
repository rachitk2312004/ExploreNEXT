package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.PartnerModerationRequest;
import com.explorenext.booking.dto.request.PartnerRegisterRequest;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PartnerResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.PartnerStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.PartnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerService {
    private final PartnerRepository partnerRepository;
    private final BookingMapper mapper;
    private final NotificationService notificationService;

    @Transactional
    public PartnerResponse register(PartnerRegisterRequest req, UUID userId) {
        if (partnerRepository.existsByUserIdAndDeletedFalse(userId)) {
            throw new BookingException("Partner profile already exists", HttpStatus.CONFLICT);
        }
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
                .status(PartnerStatus.PENDING)
                .build();
        return mapper.toPartnerResponse(partnerRepository.save(partner));
    }

    public PartnerResponse getProfile(UUID userId) {
        Partner partner = partnerRepository.findByUserIdAndDeletedFalse(userId)
                .orElseThrow(() -> new BookingException("Partner profile not found", HttpStatus.NOT_FOUND));
        return mapper.toPartnerResponse(partner);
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
    public PartnerResponse approve(UUID partnerId, UUID adminId) {
        Partner partner = findPartner(partnerId);
        partner.setStatus(PartnerStatus.APPROVED);
        partner.setApprovedAt(Instant.now());
        partner.setApprovedBy(adminId);
        partner.setRejectionReason(null);
        partnerRepository.save(partner);
        notificationService.notifyPartner(partner.getUserId(), com.explorenext.booking.enums.NotificationType.PARTNER_APPROVED,
                "Partner approved", "Your partner account has been approved.", partnerId);
        return mapper.toPartnerResponse(partner);
    }

    @Transactional
    public PartnerResponse reject(UUID partnerId, PartnerModerationRequest req) {
        Partner partner = findPartner(partnerId);
        partner.setStatus(PartnerStatus.REJECTED);
        partner.setRejectionReason(req.getRejectionReason());
        partnerRepository.save(partner);
        notificationService.notifyPartner(partner.getUserId(), com.explorenext.booking.enums.NotificationType.PARTNER_REJECTED,
                "Partner rejected", req.getRejectionReason(), partnerId);
        return mapper.toPartnerResponse(partner);
    }

    @Transactional
    public PartnerResponse suspend(UUID partnerId) {
        Partner partner = findPartner(partnerId);
        partner.setStatus(PartnerStatus.SUSPENDED);
        partnerRepository.save(partner);
        return mapper.toPartnerResponse(partner);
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
}
