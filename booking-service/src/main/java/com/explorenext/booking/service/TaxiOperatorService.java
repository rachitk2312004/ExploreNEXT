package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.TaxiOperatorUpsertRequest;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.TaxiOperatorResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.entity.TaxiOperator;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.ModerationAction;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.ModerationAuditService;
import com.explorenext.booking.repository.DriverRepository;
import com.explorenext.booking.repository.PropertyImageRepository;
import com.explorenext.booking.repository.PropertyReviewRepository;
import com.explorenext.booking.repository.TaxiOperatorRepository;
import com.explorenext.booking.repository.VehicleRepository;
import com.explorenext.booking.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Taxi operator CRUD, ownership enforcement, partner submission, and admin moderation. */
@Service
@RequiredArgsConstructor
public class TaxiOperatorService {
    public static final String PROPERTY_TYPE = "TAXI";

    private final TaxiOperatorRepository operatorRepository;
    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final TaxiMapper mapper;
    private final ModerationAuditService moderationAuditService;

    // ── Partner CRUD ────────────────────────────────────────────────────────

    public List<TaxiOperatorResponse> listForPartner(Partner partner) {
        return operatorRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId())
                .stream().map(this::buildResponse).collect(Collectors.toList());
    }

    public TaxiOperatorResponse getForPartner(Partner partner, UUID operatorId) {
        return buildResponse(requireOwned(partner, operatorId));
    }

    @Transactional
    public TaxiOperatorResponse create(Partner partner, TaxiOperatorUpsertRequest req) {
        TaxiOperator operator = TaxiOperator.builder()
                .partner(partner)
                .status(PropertyStatus.DRAFT)
                .build();
        apply(operator, req);
        return buildResponse(operatorRepository.save(operator));
    }

    @Transactional
    public TaxiOperatorResponse update(Partner partner, UUID operatorId, TaxiOperatorUpsertRequest req) {
        TaxiOperator operator = requireOwned(partner, operatorId);
        apply(operator, req);
        if (operator.getStatus() == PropertyStatus.APPROVED) {
            operator.setStatus(PropertyStatus.PENDING);
        }
        return buildResponse(operatorRepository.save(operator));
    }

    @Transactional
    public void delete(Partner partner, UUID operatorId) {
        TaxiOperator operator = requireOwned(partner, operatorId);
        operator.setDeleted(true);
        operator.setDeletedAt(Instant.now());
        operatorRepository.save(operator);
    }

    @Transactional
    public TaxiOperatorResponse partnerUpdateStatus(Partner partner, UUID operatorId, PropertyStatus target) {
        TaxiOperator operator = requireOwned(partner, operatorId);
        PropertyStatus previous = operator.getStatus();
        ModerationAction action;
        switch (target) {
            case PENDING -> {
                if (operator.getStatus() != PropertyStatus.DRAFT && operator.getStatus() != PropertyStatus.REJECTED) {
                    throw new BookingException("Only draft or rejected operators can be submitted", HttpStatus.BAD_REQUEST);
                }
                if (vehicleRepository.countByOperator_IdAndDeletedFalse(operatorId) == 0) {
                    throw new BookingException("Add at least one vehicle before submitting", HttpStatus.BAD_REQUEST);
                }
                operator.setStatus(PropertyStatus.PENDING);
                action = ModerationAction.SUBMITTED;
            }
            case DRAFT -> {
                operator.setStatus(PropertyStatus.DRAFT);
                action = ModerationAction.WITHDRAWN;
            }
            default -> throw new BookingException("Partners can only submit or withdraw an operator", HttpStatus.FORBIDDEN);
        }
        TaxiOperator saved = operatorRepository.save(operator);
        moderationAuditService.record(PlatformEntityType.TAXI, operatorId, previous.name(),
                saved.getStatus().name(), action, partner.getUserId(), null);
        return buildResponse(saved);
    }

    // ── Admin moderation ──────────────────────────────────────────────────────

    public PageResponse<TaxiOperatorResponse> adminList(PropertyStatus status, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        Page<TaxiOperator> operators = status == null
                ? operatorRepository.findAll(p)
                : operatorRepository.findByStatusAndDeletedFalse(status, p);
        return PageResponse.from(operators.map(this::buildResponse));
    }

    public TaxiOperatorResponse adminGet(UUID operatorId) {
        return buildResponse(requireOperator(operatorId));
    }

    @Transactional
    public TaxiOperatorResponse adminModerate(UUID operatorId, PropertyStatus target, String note) {
        TaxiOperator operator = requireOperator(operatorId);
        PropertyStatus previous = operator.getStatus();
        ModerationAction action;
        switch (target) {
            case APPROVED -> {
                operator.setStatus(PropertyStatus.APPROVED);
                action = ModerationAction.APPROVED;
            }
            case REJECTED -> {
                operator.setStatus(PropertyStatus.REJECTED);
                action = ModerationAction.REJECTED;
            }
            case SUSPENDED -> {
                operator.setStatus(PropertyStatus.SUSPENDED);
                action = ModerationAction.SUSPENDED;
            }
            default -> throw new BookingException("Unsupported moderation status", HttpStatus.BAD_REQUEST);
        }
        operator.setModerationNote(note);
        TaxiOperator saved = operatorRepository.save(operator);
        moderationAuditService.record(PlatformEntityType.TAXI, operatorId, previous.name(),
                saved.getStatus().name(), action, currentActor(), note);
        return buildResponse(saved);
    }

    @Transactional
    public TaxiOperatorResponse adminRestore(UUID operatorId, String note) {
        TaxiOperator operator = requireOperator(operatorId);
        if (operator.getStatus() != PropertyStatus.SUSPENDED) {
            throw new BookingException("Only suspended operators can be restored", HttpStatus.BAD_REQUEST);
        }
        PropertyStatus previous = operator.getStatus();
        operator.setStatus(PropertyStatus.APPROVED);
        operator.setModerationNote(note);
        TaxiOperator saved = operatorRepository.save(operator);
        moderationAuditService.record(PlatformEntityType.TAXI, operatorId, previous.name(),
                saved.getStatus().name(), ModerationAction.RESTORED, currentActor(), note);
        return buildResponse(saved);
    }

    private UUID currentActor() {
        try {
            return SecurityUtils.currentUserId();
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ── Shared helpers ──────────────────────────────────────────────────────

    public TaxiOperator requireOwned(Partner partner, UUID operatorId) {
        TaxiOperator operator = operatorRepository.findByIdAndDeletedFalse(operatorId)
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));
        if (!operator.getPartner().getId().equals(partner.getId())) {
            throw new BookingException("You do not own this operator", HttpStatus.FORBIDDEN);
        }
        return operator;
    }

    public TaxiOperator requireOperator(UUID operatorId) {
        return operatorRepository.findByIdAndDeletedFalse(operatorId)
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));
    }

    public TaxiOperatorResponse buildResponse(TaxiOperator operator) {
        List<PropertyImage> images = imageRepository
                .findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(PropertyImageService.OWNER_TAXI_OPERATOR, operator.getId());
        long vehicleCount = vehicleRepository.countByOperator_IdAndDeletedFalse(operator.getId());
        long driverCount = driverRepository.countByOperator_IdAndDeletedFalse(operator.getId());
        Double avg = reviewRepository.averageRating(PROPERTY_TYPE, operator.getId());
        long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(PROPERTY_TYPE, operator.getId());
        return mapper.toOperator(operator, images, vehicleCount, driverCount, avg, reviewCount);
    }

    private void apply(TaxiOperator o, TaxiOperatorUpsertRequest req) {
        o.setName(req.getName());
        o.setDescription(req.getDescription());
        o.setOperatingCities(toCsv(req.getOperatingCities()));
        o.setBaseCity(req.getBaseCity());
        o.setCountry(blankToDefault(req.getCountry(), "India"));
        o.setOperatingHours(req.getOperatingHours());
        o.setContactNumber(req.getContactNumber());
        o.setContactEmail(req.getContactEmail());
        o.setGstNumber(req.getGstNumber());
        o.setLicenseNumber(req.getLicenseNumber());
        o.setInsuranceNumber(req.getInsuranceNumber());
        o.setLatitude(req.getLatitude());
        o.setLongitude(req.getLongitude());
        o.setCurrency(blankToDefault(req.getCurrency(), "INR"));
        o.setNightSurchargePercent(nz(req.getNightSurchargePercent()));
        o.setNightStartHour(req.getNightStartHour());
        o.setNightEndHour(req.getNightEndHour());
        o.setAirportSurcharge(nz(req.getAirportSurcharge()));
        o.setWaitingChargePerMinute(nz(req.getWaitingChargePerMinute()));
        o.setSurgeMultiplier(req.getSurgeMultiplier() == null || req.getSurgeMultiplier().signum() <= 0
                ? BigDecimal.ONE : req.getSurgeMultiplier());
        o.setMinimumFare(nz(req.getMinimumFare()));
        o.setInstantBook(req.isInstantBook());
        o.setCoverImageUrl(req.getCoverImageUrl());
    }

    private String toCsv(List<String> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.stream().filter(v -> v != null && !v.isBlank()).map(String::trim)
                .distinct().collect(Collectors.joining(","));
    }

    private String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
