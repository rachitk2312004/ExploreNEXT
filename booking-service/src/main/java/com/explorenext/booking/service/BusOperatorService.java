package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.BusOperatorUpsertRequest;
import com.explorenext.booking.dto.response.BusOperatorResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.BusOperator;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.ModerationAction;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.ModerationAuditService;
import com.explorenext.booking.repository.*;
import com.explorenext.booking.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusOperatorService {
    public static final String PROPERTY_TYPE = "BUS";

    private final BusOperatorRepository operatorRepository;
    private final BusRepository busRepository;
    private final BusRouteRepository routeRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final BusMapper mapper;
    private final ModerationAuditService moderationAuditService;

    public List<BusOperatorResponse> listForPartner(Partner partner) {
        return operatorRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId())
                .stream().map(this::buildResponse).collect(Collectors.toList());
    }

    public BusOperatorResponse getForPartner(Partner partner, UUID operatorId) {
        return buildResponse(requireOwned(partner, operatorId));
    }

    @Transactional
    public BusOperatorResponse create(Partner partner, BusOperatorUpsertRequest req) {
        BusOperator op = BusOperator.builder().partner(partner).status(PropertyStatus.DRAFT).build();
        apply(op, req);
        return buildResponse(operatorRepository.save(op));
    }

    @Transactional
    public BusOperatorResponse update(Partner partner, UUID operatorId, BusOperatorUpsertRequest req) {
        BusOperator op = requireOwned(partner, operatorId);
        apply(op, req);
        if (op.getStatus() == PropertyStatus.APPROVED) op.setStatus(PropertyStatus.PENDING);
        return buildResponse(operatorRepository.save(op));
    }

    @Transactional
    public void delete(Partner partner, UUID operatorId) {
        BusOperator op = requireOwned(partner, operatorId);
        op.setDeleted(true);
        op.setDeletedAt(Instant.now());
        operatorRepository.save(op);
    }

    @Transactional
    public BusOperatorResponse partnerUpdateStatus(Partner partner, UUID operatorId, PropertyStatus target) {
        BusOperator op = requireOwned(partner, operatorId);
        PropertyStatus previous = op.getStatus();
        ModerationAction action;
        switch (target) {
            case PENDING -> {
                if (op.getStatus() != PropertyStatus.DRAFT && op.getStatus() != PropertyStatus.REJECTED) {
                    throw new BookingException("Only draft or rejected operators can be submitted", HttpStatus.BAD_REQUEST);
                }
                if (busRepository.countByOperator_IdAndDeletedFalse(operatorId) == 0) {
                    throw new BookingException("Add at least one bus before submitting", HttpStatus.BAD_REQUEST);
                }
                if (routeRepository.countByOperator_IdAndDeletedFalse(operatorId) == 0) {
                    throw new BookingException("Add at least one route before submitting", HttpStatus.BAD_REQUEST);
                }
                op.setStatus(PropertyStatus.PENDING);
                action = ModerationAction.SUBMITTED;
            }
            case DRAFT -> {
                op.setStatus(PropertyStatus.DRAFT);
                action = ModerationAction.WITHDRAWN;
            }
            default -> throw new BookingException("Partners can only submit or withdraw", HttpStatus.FORBIDDEN);
        }
        BusOperator saved = operatorRepository.save(op);
        moderationAuditService.record(PlatformEntityType.BUS, operatorId, previous.name(),
                saved.getStatus().name(), action, partner.getUserId(), null);
        return buildResponse(saved);
    }

    public PageResponse<BusOperatorResponse> adminList(PropertyStatus status, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        Page<BusOperator> ops = status == null
                ? operatorRepository.findByDeletedFalse(p)
                : operatorRepository.findByStatusAndDeletedFalse(status, p);
        return PageResponse.from(ops.map(this::buildResponse));
    }

    public BusOperatorResponse adminGet(UUID operatorId) {
        return buildResponse(requireOperator(operatorId));
    }

    @Transactional
    public BusOperatorResponse adminModerate(UUID operatorId, PropertyStatus target, String note) {
        BusOperator op = requireOperator(operatorId);
        PropertyStatus previous = op.getStatus();
        ModerationAction action;
        switch (target) {
            case APPROVED -> { op.setStatus(PropertyStatus.APPROVED); action = ModerationAction.APPROVED; }
            case REJECTED -> { op.setStatus(PropertyStatus.REJECTED); action = ModerationAction.REJECTED; }
            case SUSPENDED -> { op.setStatus(PropertyStatus.SUSPENDED); action = ModerationAction.SUSPENDED; }
            default -> throw new BookingException("Unsupported moderation status", HttpStatus.BAD_REQUEST);
        }
        op.setModerationNote(note);
        BusOperator saved = operatorRepository.save(op);
        moderationAuditService.record(PlatformEntityType.BUS, operatorId, previous.name(),
                saved.getStatus().name(), action, currentActor(), note);
        return buildResponse(saved);
    }

    @Transactional
    public BusOperatorResponse adminRestore(UUID operatorId, String note) {
        BusOperator op = requireOperator(operatorId);
        if (op.getStatus() != PropertyStatus.SUSPENDED) {
            throw new BookingException("Only suspended operators can be restored", HttpStatus.BAD_REQUEST);
        }
        PropertyStatus previous = op.getStatus();
        op.setStatus(PropertyStatus.APPROVED);
        op.setModerationNote(note);
        BusOperator saved = operatorRepository.save(op);
        moderationAuditService.record(PlatformEntityType.BUS, operatorId, previous.name(),
                saved.getStatus().name(), ModerationAction.RESTORED, currentActor(), note);
        return buildResponse(saved);
    }

    public BusOperator requireOwned(Partner partner, UUID operatorId) {
        BusOperator op = operatorRepository.findByIdAndDeletedFalse(operatorId)
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));
        if (!op.getPartner().getId().equals(partner.getId())) {
            throw new BookingException("You do not own this operator", HttpStatus.FORBIDDEN);
        }
        return op;
    }

    public BusOperator requireOperator(UUID operatorId) {
        return operatorRepository.findByIdAndDeletedFalse(operatorId)
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));
    }

    public BusOperator requireApproved(UUID operatorId) {
        BusOperator op = requireOperator(operatorId);
        if (op.getStatus() != PropertyStatus.APPROVED) {
            throw new BookingException("Operator is not available for booking", HttpStatus.BAD_REQUEST);
        }
        return op;
    }

    public BusOperatorResponse buildResponse(BusOperator op) {
        List<PropertyImage> images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_BUS_OPERATOR, op.getId());
        long busCount = busRepository.countByOperator_IdAndDeletedFalse(op.getId());
        long routeCount = routeRepository.countByOperator_IdAndDeletedFalse(op.getId());
        Double avg = reviewRepository.averageRating(PROPERTY_TYPE, op.getId());
        long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(PROPERTY_TYPE, op.getId());
        return mapper.toOperator(op, images, busCount, routeCount, avg, reviewCount);
    }

    private UUID currentActor() {
        try { return SecurityUtils.currentUserId(); } catch (RuntimeException e) { return null; }
    }

    private void apply(BusOperator o, BusOperatorUpsertRequest req) {
        o.setName(req.getName());
        o.setDescription(req.getDescription());
        o.setOperatingRegions(toCsv(req.getOperatingRegions()));
        o.setBaseRegion(req.getBaseRegion());
        o.setCountry(blank(req.getCountry(), "India"));
        o.setContactNumber(req.getContactNumber());
        o.setContactEmail(req.getContactEmail());
        o.setGstNumber(req.getGstNumber());
        o.setLicenseNumber(req.getLicenseNumber());
        o.setInsuranceNumber(req.getInsuranceNumber());
        o.setCurrency(blank(req.getCurrency(), "INR"));
        if (req.getBaseFare() != null) o.setBaseFare(req.getBaseFare());
        if (req.getPerKmRate() != null) o.setPerKmRate(req.getPerKmRate());
        if (req.getWeekendSurchargePercent() != null) o.setWeekendSurchargePercent(req.getWeekendSurchargePercent());
        if (req.getSeasonalMultiplier() != null && req.getSeasonalMultiplier().signum() > 0) {
            o.setSeasonalMultiplier(req.getSeasonalMultiplier());
        }
        if (req.getPlatformFeePercent() != null) o.setPlatformFeePercent(req.getPlatformFeePercent());
        if (req.getGstPercent() != null) o.setGstPercent(req.getGstPercent());
        o.setCoverImageUrl(req.getCoverImageUrl());
    }

    private String toCsv(List<String> values) {
        if (values == null || values.isEmpty()) return null;
        return values.stream().filter(v -> v != null && !v.isBlank()).map(String::trim)
                .distinct().collect(Collectors.joining(","));
    }

    private String blank(String v, String fallback) {
        return v == null || v.isBlank() ? fallback : v;
    }
}
