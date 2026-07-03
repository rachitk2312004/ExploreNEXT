package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.*;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.ModerationAction;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.ModerationAuditService;
import com.explorenext.booking.repository.*;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.transport.fare.FareEngine;
import com.explorenext.booking.transport.rental.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BikeOperatorService {
    public static final String PROPERTY_TYPE = "BIKE";
    private final BikeRentalOperatorRepository operatorRepository;
    private final BikeRepository bikeRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final BikeMapper mapper;
    private final ModerationAuditService moderationAuditService;

    public List<BikeOperatorResponse> listForPartner(Partner partner) {
        return operatorRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId())
                .stream().map(this::buildResponse).collect(Collectors.toList());
    }

    public BikeOperatorResponse getForPartner(Partner partner, UUID id) {
        return buildResponse(requireOwned(partner, id));
    }

    @Transactional
    public BikeOperatorResponse create(Partner partner, BikeOperatorUpsertRequest req) {
        BikeRentalOperator op = BikeRentalOperator.builder().partner(partner).status(PropertyStatus.DRAFT).build();
        apply(op, req);
        return buildResponse(operatorRepository.save(op));
    }

    @Transactional
    public BikeOperatorResponse update(Partner partner, UUID id, BikeOperatorUpsertRequest req) {
        BikeRentalOperator op = requireOwned(partner, id);
        apply(op, req);
        if (op.getStatus() == PropertyStatus.APPROVED) op.setStatus(PropertyStatus.PENDING);
        return buildResponse(operatorRepository.save(op));
    }

    @Transactional
    public void delete(Partner partner, UUID id) {
        BikeRentalOperator op = requireOwned(partner, id);
        op.setDeleted(true);
        op.setDeletedAt(Instant.now());
        operatorRepository.save(op);
    }

    @Transactional
    public BikeOperatorResponse partnerUpdateStatus(Partner partner, UUID id, PropertyStatus target) {
        BikeRentalOperator op = requireOwned(partner, id);
        PropertyStatus prev = op.getStatus();
        ModerationAction action;
        switch (target) {
            case PENDING -> {
                if (op.getStatus() != PropertyStatus.DRAFT && op.getStatus() != PropertyStatus.REJECTED)
                    throw new BookingException("Only draft or rejected operators can be submitted", HttpStatus.BAD_REQUEST);
                if (bikeRepository.countByOperator_IdAndDeletedFalse(id) == 0)
                    throw new BookingException("Add at least one bike before submitting", HttpStatus.BAD_REQUEST);
                op.setStatus(PropertyStatus.PENDING);
                action = ModerationAction.SUBMITTED;
            }
            case DRAFT -> { op.setStatus(PropertyStatus.DRAFT); action = ModerationAction.WITHDRAWN; }
            default -> throw new BookingException("Partners can only submit or withdraw", HttpStatus.FORBIDDEN);
        }
        BikeRentalOperator saved = operatorRepository.save(op);
        moderationAuditService.record(PlatformEntityType.BIKE, id, prev.name(), saved.getStatus().name(), action, partner.getUserId(), null);
        return buildResponse(saved);
    }

    public PageResponse<BikeOperatorResponse> adminList(PropertyStatus status, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        Page<BikeRentalOperator> ops = status == null ? operatorRepository.findByDeletedFalse(p)
                : operatorRepository.findByStatusAndDeletedFalse(status, p);
        return PageResponse.from(ops.map(this::buildResponse));
    }

    public BikeOperatorResponse adminGet(UUID id) { return buildResponse(requireOperator(id)); }

    @Transactional
    public BikeOperatorResponse adminModerate(UUID id, PropertyStatus target, String note) {
        BikeRentalOperator op = requireOperator(id);
        PropertyStatus prev = op.getStatus();
        ModerationAction action = switch (target) {
            case APPROVED -> ModerationAction.APPROVED;
            case REJECTED -> ModerationAction.REJECTED;
            case SUSPENDED -> ModerationAction.SUSPENDED;
            default -> throw new BookingException("Unsupported status", HttpStatus.BAD_REQUEST);
        };
        op.setStatus(target);
        op.setModerationNote(note);
        BikeRentalOperator saved = operatorRepository.save(op);
        moderationAuditService.record(PlatformEntityType.BIKE, id, prev.name(), saved.getStatus().name(), action, currentActor(), note);
        return buildResponse(saved);
    }

    @Transactional
    public BikeOperatorResponse adminRestore(UUID id, String note) {
        BikeRentalOperator op = requireOperator(id);
        if (op.getStatus() != PropertyStatus.SUSPENDED)
            throw new BookingException("Only suspended operators can be restored", HttpStatus.BAD_REQUEST);
        PropertyStatus prev = op.getStatus();
        op.setStatus(PropertyStatus.APPROVED);
        op.setModerationNote(note);
        BikeRentalOperator saved = operatorRepository.save(op);
        moderationAuditService.record(PlatformEntityType.BIKE, id, prev.name(), saved.getStatus().name(),
                ModerationAction.RESTORED, currentActor(), note);
        return buildResponse(saved);
    }

    public BikeRentalOperator requireOwned(Partner partner, UUID id) {
        BikeRentalOperator op = operatorRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));
        if (!op.getPartner().getId().equals(partner.getId()))
            throw new BookingException("You do not own this operator", HttpStatus.FORBIDDEN);
        return op;
    }

    public BikeRentalOperator requireOperator(UUID id) {
        return operatorRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));
    }

    public BikeRentalOperator requireApproved(UUID id) {
        BikeRentalOperator op = requireOperator(id);
        if (op.getStatus() != PropertyStatus.APPROVED)
            throw new BookingException("Operator is not available", HttpStatus.BAD_REQUEST);
        return op;
    }

    public BikeOperatorResponse buildResponse(BikeRentalOperator op) {
        var images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_BIKE_OPERATOR, op.getId());
        long bikes = bikeRepository.countByOperator_IdAndDeletedFalse(op.getId());
        Double avg = reviewRepository.averageRating(PROPERTY_TYPE, op.getId());
        long reviews = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(PROPERTY_TYPE, op.getId());
        return mapper.toOperator(op, images, bikes, avg, reviews);
    }

    private UUID currentActor() {
        try { return SecurityUtils.currentUserId(); } catch (RuntimeException e) { return null; }
    }

    private void apply(BikeRentalOperator o, BikeOperatorUpsertRequest req) {
        o.setName(req.getName());
        o.setDescription(req.getDescription());
        o.setOperatingLocations(hotelCsv(req.getOperatingLocations()));
        o.setBaseCity(req.getBaseCity());
        o.setCountry(blank(req.getCountry(), "India"));
        o.setBusinessHours(req.getBusinessHours());
        o.setContactNumber(req.getContactNumber());
        o.setContactEmail(req.getContactEmail());
        o.setGstNumber(req.getGstNumber());
        o.setLicenseNumber(req.getLicenseNumber());
        o.setInsuranceNumber(req.getInsuranceNumber());
        if (req.getCurrency() != null) o.setCurrency(req.getCurrency());
        if (req.getHourlyRate() != null) o.setHourlyRate(req.getHourlyRate());
        if (req.getHalfDayRate() != null) o.setHalfDayRate(req.getHalfDayRate());
        if (req.getFullDayRate() != null) o.setFullDayRate(req.getFullDayRate());
        if (req.getWeeklyRate() != null) o.setWeeklyRate(req.getWeeklyRate());
        if (req.getMonthlyRate() != null) o.setMonthlyRate(req.getMonthlyRate());
        if (req.getWeekendSurchargePercent() != null) o.setWeekendSurchargePercent(req.getWeekendSurchargePercent());
        if (req.getSeasonalMultiplier() != null) o.setSeasonalMultiplier(req.getSeasonalMultiplier());
        if (req.getDepositAmount() != null) o.setDepositAmount(req.getDepositAmount());
        if (req.getDepositPercent() != null) o.setDepositPercent(req.getDepositPercent());
        if (req.getLateFeePerHour() != null) o.setLateFeePerHour(req.getLateFeePerHour());
        if (req.getDamageFeeFlat() != null) o.setDamageFeeFlat(req.getDamageFeeFlat());
        if (req.getFuelPolicy() != null) o.setFuelPolicy(FuelPolicy.valueOf(req.getFuelPolicy()));
        if (req.getIncludedKmPerDay() != null) o.setIncludedKmPerDay(req.getIncludedKmPerDay());
        if (req.getExtraKmRate() != null) o.setExtraKmRate(req.getExtraKmRate());
        if (req.getPlatformFeePercent() != null) o.setPlatformFeePercent(req.getPlatformFeePercent());
        if (req.getGstPercent() != null) o.setGstPercent(req.getGstPercent());
        o.setCoverImageUrl(req.getCoverImageUrl());
    }

    private String hotelCsv(List<String> v) {
        if (v == null || v.isEmpty()) return null;
        return v.stream().filter(s -> s != null && !s.isBlank()).map(String::trim).distinct().collect(Collectors.joining(","));
    }

    private String blank(String s, String fb) { return s == null || s.isBlank() ? fb : s; }
}
