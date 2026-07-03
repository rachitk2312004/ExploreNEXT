package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.CarOperatorUpsertRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.*;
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

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CarOperatorService {
    public static final String PROPERTY_TYPE = "CAR";
    private final CarRentalOperatorRepository operatorRepository;
    private final CarRepository carRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final CarMapper mapper;
    private final ModerationAuditService moderationAuditService;

    public List<CarOperatorResponse> listForPartner(Partner partner) {
        return operatorRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId())
                .stream().map(this::buildResponse).collect(Collectors.toList());
    }

    public CarOperatorResponse getForPartner(Partner partner, UUID id) {
        return buildResponse(requireOwned(partner, id));
    }

    @Transactional
    public CarOperatorResponse create(Partner partner, CarOperatorUpsertRequest req) {
        CarRentalOperator op = CarRentalOperator.builder().partner(partner).status(PropertyStatus.DRAFT).build();
        apply(op, req);
        return buildResponse(operatorRepository.save(op));
    }

    @Transactional
    public CarOperatorResponse update(Partner partner, UUID id, CarOperatorUpsertRequest req) {
        CarRentalOperator op = requireOwned(partner, id);
        apply(op, req);
        if (op.getStatus() == PropertyStatus.APPROVED) op.setStatus(PropertyStatus.PENDING);
        return buildResponse(operatorRepository.save(op));
    }

    @Transactional
    public void delete(Partner partner, UUID id) {
        CarRentalOperator op = requireOwned(partner, id);
        op.setDeleted(true);
        op.setDeletedAt(java.time.Instant.now());
        operatorRepository.save(op);
    }

    @Transactional
    public CarOperatorResponse partnerUpdateStatus(Partner partner, UUID id, PropertyStatus target) {
        CarRentalOperator op = requireOwned(partner, id);
        PropertyStatus prev = op.getStatus();
        ModerationAction action;
        switch (target) {
            case PENDING -> {
                if (op.getStatus() != PropertyStatus.DRAFT && op.getStatus() != PropertyStatus.REJECTED)
                    throw new BookingException("Only draft or rejected operators can be submitted", HttpStatus.BAD_REQUEST);
                if (carRepository.countByOperator_IdAndDeletedFalse(id) == 0)
                    throw new BookingException("Add at least one car before submitting", HttpStatus.BAD_REQUEST);
                op.setStatus(PropertyStatus.PENDING);
                action = ModerationAction.SUBMITTED;
            }
            case DRAFT -> { op.setStatus(PropertyStatus.DRAFT); action = ModerationAction.WITHDRAWN; }
            default -> throw new BookingException("Partners can only submit or withdraw", HttpStatus.FORBIDDEN);
        }
        CarRentalOperator saved = operatorRepository.save(op);
        moderationAuditService.record(PlatformEntityType.CAR, id, prev.name(), saved.getStatus().name(), action, partner.getUserId(), null);
        return buildResponse(saved);
    }

    public PageResponse<CarOperatorResponse> adminList(PropertyStatus status, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        Page<CarRentalOperator> ops = status == null ? operatorRepository.findByDeletedFalse(p)
                : operatorRepository.findByStatusAndDeletedFalse(status, p);
        return PageResponse.from(ops.map(this::buildResponse));
    }

    public CarOperatorResponse adminGet(UUID id) { return buildResponse(requireOperator(id)); }

    @Transactional
    public CarOperatorResponse adminModerate(UUID id, PropertyStatus target, String note) {
        CarRentalOperator op = requireOperator(id);
        PropertyStatus prev = op.getStatus();
        ModerationAction action = switch (target) {
            case APPROVED -> ModerationAction.APPROVED;
            case REJECTED -> ModerationAction.REJECTED;
            case SUSPENDED -> ModerationAction.SUSPENDED;
            default -> throw new BookingException("Unsupported status", HttpStatus.BAD_REQUEST);
        };
        op.setStatus(target);
        op.setModerationNote(note);
        CarRentalOperator saved = operatorRepository.save(op);
        moderationAuditService.record(PlatformEntityType.CAR, id, prev.name(), saved.getStatus().name(), action, currentActor(), note);
        return buildResponse(saved);
    }

    @Transactional
    public CarOperatorResponse adminRestore(UUID id, String note) {
        CarRentalOperator op = requireOperator(id);
        if (op.getStatus() != PropertyStatus.SUSPENDED)
            throw new BookingException("Only suspended operators can be restored", HttpStatus.BAD_REQUEST);
        PropertyStatus prev = op.getStatus();
        op.setStatus(PropertyStatus.APPROVED);
        op.setModerationNote(note);
        CarRentalOperator saved = operatorRepository.save(op);
        moderationAuditService.record(PlatformEntityType.CAR, id, prev.name(), saved.getStatus().name(),
                ModerationAction.RESTORED, currentActor(), note);
        return buildResponse(saved);
    }

    public CarRentalOperator requireOwned(Partner partner, UUID id) {
        CarRentalOperator op = operatorRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));
        if (!op.getPartner().getId().equals(partner.getId()))
            throw new BookingException("You do not own this operator", HttpStatus.FORBIDDEN);
        return op;
    }

    public CarRentalOperator requireOperator(UUID id) {
        return operatorRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));
    }

    public CarRentalOperator requireApproved(UUID id) {
        CarRentalOperator op = requireOperator(id);
        if (op.getStatus() != PropertyStatus.APPROVED)
            throw new BookingException("Operator is not available", HttpStatus.BAD_REQUEST);
        return op;
    }

    public CarOperatorResponse buildResponse(CarRentalOperator op) {
        var images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_CAR_OPERATOR, op.getId());
        long cars = carRepository.countByOperator_IdAndDeletedFalse(op.getId());
        Double avg = reviewRepository.averageRating(PROPERTY_TYPE, op.getId());
        long reviews = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(PROPERTY_TYPE, op.getId());
        return mapper.toOperator(op, images, cars, avg, reviews);
    }

    private UUID currentActor() {
        try { return SecurityUtils.currentUserId(); } catch (RuntimeException e) { return null; }
    }

    private void apply(CarRentalOperator o, CarOperatorUpsertRequest req) {
        o.setName(req.getName());
        o.setDescription(req.getDescription());
        o.setOperatingCities(hotelCsv(req.getOperatingCities()));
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
        if (req.getDailyRate() != null) o.setDailyRate(req.getDailyRate());
        if (req.getWeeklyRate() != null) o.setWeeklyRate(req.getWeeklyRate());
        if (req.getMonthlyRate() != null) o.setMonthlyRate(req.getMonthlyRate());
        if (req.getWeekendSurchargePercent() != null) o.setWeekendSurchargePercent(req.getWeekendSurchargePercent());
        if (req.getSeasonalMultiplier() != null) o.setSeasonalMultiplier(req.getSeasonalMultiplier());
        if (req.getAirportPickupSurcharge() != null) o.setAirportPickupSurcharge(req.getAirportPickupSurcharge());
        if (req.getAirportReturnSurcharge() != null) o.setAirportReturnSurcharge(req.getAirportReturnSurcharge());
        if (req.getInsuranceFeeFlat() != null) o.setInsuranceFeeFlat(req.getInsuranceFeeFlat());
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
