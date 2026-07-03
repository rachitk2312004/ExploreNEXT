package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.HouseUpsertRequest;
import com.explorenext.booking.dto.response.HouseResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.House;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.ModerationAction;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.ModerationAuditService;
import com.explorenext.booking.repository.PropertyImageRepository;
import com.explorenext.booking.repository.PropertyReviewRepository;
import com.explorenext.booking.repository.HouseRepository;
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

/** House/homestay CRUD, ownership enforcement, partner submission, and admin moderation. */
@Service
@RequiredArgsConstructor
public class HouseService {
    public static final String PROPERTY_TYPE = "HOUSE";

    private final HouseRepository houseRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final AmenityService amenityService;
    private final HouseMapper mapper;
    private final ModerationAuditService moderationAuditService;

    // ── Partner CRUD ────────────────────────────────────────────────────────

    public List<HouseResponse> listForPartner(Partner partner) {
        return houseRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId())
                .stream().map(this::buildResponse).collect(Collectors.toList());
    }

    public HouseResponse getForPartner(Partner partner, UUID houseId) {
        return buildResponse(requireOwned(partner, houseId));
    }

    @Transactional
    public HouseResponse create(Partner partner, HouseUpsertRequest req) {
        amenityService.requireValid(req.getAmenities());
        House house = House.builder()
                .partner(partner)
                .status(PropertyStatus.DRAFT)
                .build();
        apply(house, req);
        return buildResponse(houseRepository.save(house));
    }

    @Transactional
    public HouseResponse update(Partner partner, UUID houseId, HouseUpsertRequest req) {
        amenityService.requireValid(req.getAmenities());
        House house = requireOwned(partner, houseId);
        apply(house, req);
        if (house.getStatus() == PropertyStatus.APPROVED) {
            house.setStatus(PropertyStatus.PENDING);
        }
        return buildResponse(houseRepository.save(house));
    }

    @Transactional
    public void delete(Partner partner, UUID houseId) {
        House house = requireOwned(partner, houseId);
        house.setDeleted(true);
        house.setDeletedAt(Instant.now());
        houseRepository.save(house);
    }

    @Transactional
    public HouseResponse partnerUpdateStatus(Partner partner, UUID houseId, PropertyStatus target) {
        House house = requireOwned(partner, houseId);
        PropertyStatus previous = house.getStatus();
        ModerationAction action;
        switch (target) {
            case PENDING -> {
                if (house.getStatus() != PropertyStatus.DRAFT && house.getStatus() != PropertyStatus.REJECTED) {
                    throw new BookingException("Only draft or rejected properties can be submitted", HttpStatus.BAD_REQUEST);
                }
                if (house.getBasePrice() == null || house.getBasePrice().compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BookingException("Set a nightly base price before submitting", HttpStatus.BAD_REQUEST);
                }
                house.setStatus(PropertyStatus.PENDING);
                action = ModerationAction.SUBMITTED;
            }
            case DRAFT -> {
                house.setStatus(PropertyStatus.DRAFT);
                action = ModerationAction.WITHDRAWN;
            }
            default -> throw new BookingException("Partners can only submit or withdraw a property", HttpStatus.FORBIDDEN);
        }
        House saved = houseRepository.save(house);
        moderationAuditService.record(PlatformEntityType.HOUSE, houseId, previous.name(),
                saved.getStatus().name(), action, partner.getUserId(), null);
        return buildResponse(saved);
    }

    // ── Admin moderation ──────────────────────────────────────────────────────

    public PageResponse<HouseResponse> adminList(PropertyStatus status, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        Page<House> houses = status == null
                ? houseRepository.findAll(p)
                : houseRepository.findByStatusAndDeletedFalse(status, p);
        return PageResponse.from(houses.map(this::buildResponse));
    }

    public HouseResponse adminGet(UUID houseId) {
        return buildResponse(requireHouse(houseId));
    }

    @Transactional
    public HouseResponse adminModerate(UUID houseId, PropertyStatus target, String note) {
        House house = houseRepository.findByIdAndDeletedFalse(houseId)
                .orElseThrow(() -> new BookingException("Property not found", HttpStatus.NOT_FOUND));
        PropertyStatus previous = house.getStatus();
        ModerationAction action;
        switch (target) {
            case APPROVED -> {
                house.setStatus(PropertyStatus.APPROVED);
                action = ModerationAction.APPROVED;
            }
            case REJECTED -> {
                house.setStatus(PropertyStatus.REJECTED);
                action = ModerationAction.REJECTED;
            }
            case SUSPENDED -> {
                house.setStatus(PropertyStatus.SUSPENDED);
                action = ModerationAction.SUSPENDED;
            }
            default -> throw new BookingException("Unsupported moderation status", HttpStatus.BAD_REQUEST);
        }
        house.setModerationNote(note);
        House saved = houseRepository.save(house);
        moderationAuditService.record(PlatformEntityType.HOUSE, houseId, previous.name(),
                saved.getStatus().name(), action, currentActor(), note);
        return buildResponse(saved);
    }

    @Transactional
    public HouseResponse adminRestore(UUID houseId, String note) {
        House house = houseRepository.findByIdAndDeletedFalse(houseId)
                .orElseThrow(() -> new BookingException("Property not found", HttpStatus.NOT_FOUND));
        if (house.getStatus() != PropertyStatus.SUSPENDED) {
            throw new BookingException("Only suspended properties can be restored", HttpStatus.BAD_REQUEST);
        }
        PropertyStatus previous = house.getStatus();
        house.setStatus(PropertyStatus.APPROVED);
        house.setModerationNote(note);
        House saved = houseRepository.save(house);
        moderationAuditService.record(PlatformEntityType.HOUSE, houseId, previous.name(),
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

    public House requireOwned(Partner partner, UUID houseId) {
        House house = houseRepository.findByIdAndDeletedFalse(houseId)
                .orElseThrow(() -> new BookingException("Property not found", HttpStatus.NOT_FOUND));
        if (!house.getPartner().getId().equals(partner.getId())) {
            throw new BookingException("You do not own this property", HttpStatus.FORBIDDEN);
        }
        return house;
    }

    public House requireHouse(UUID houseId) {
        return houseRepository.findByIdAndDeletedFalse(houseId)
                .orElseThrow(() -> new BookingException("Property not found", HttpStatus.NOT_FOUND));
    }

    public HouseResponse buildResponse(House house) {
        List<PropertyImage> images = imageRepository
                .findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(PropertyImageService.OWNER_HOUSE, house.getId());
        Double avg = reviewRepository.averageRating(PROPERTY_TYPE, house.getId());
        long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(PROPERTY_TYPE, house.getId());
        return mapper.toHouse(house, images, avg, reviewCount);
    }

    private void apply(House house, HouseUpsertRequest req) {
        house.setName(req.getName());
        house.setDescription(req.getDescription());
        house.setHouseType(req.getHouseType());
        house.setBedrooms(req.getBedrooms());
        house.setBathrooms(req.getBathrooms());
        house.setBeds(req.getBeds());
        house.setMaxGuests(req.getMaxGuests());
        house.setBaseGuests(Math.min(req.getBaseGuests(), req.getMaxGuests()));
        house.setKitchen(req.isKitchen());
        house.setParking(req.isParking());
        house.setWifi(req.isWifi());
        house.setAirConditioning(req.isAirConditioning());
        house.setPetFriendly(req.isPetFriendly());
        house.setHouseRules(req.getHouseRules());
        house.setAmenities(amenitiesCsv(req.getAmenities()));
        house.setAddressLine1(req.getAddressLine1());
        house.setCity(req.getCity());
        house.setState(req.getState());
        house.setCountry(req.getCountry() == null || req.getCountry().isBlank() ? "India" : req.getCountry());
        house.setPincode(req.getPincode());
        house.setLatitude(req.getLatitude());
        house.setLongitude(req.getLongitude());
        house.setMapsLink(req.getMapsLink());
        house.setContactNumber(req.getContactNumber());
        house.setContactEmail(req.getContactEmail());
        house.setCheckInTime(req.getCheckInTime());
        house.setCheckOutTime(req.getCheckOutTime());
        house.setCancellationPolicy(req.getCancellationPolicy());
        house.setBasePrice(req.getBasePrice());
        house.setWeekendPrice(req.getWeekendPrice());
        house.setCleaningFee(req.getCleaningFee());
        house.setSecurityDeposit(req.getSecurityDeposit());
        house.setExtraGuestFee(req.getExtraGuestFee());
        house.setDiscountPercent(req.getDiscountPercent() == null ? BigDecimal.ZERO : req.getDiscountPercent());
        house.setCurrency(req.getCurrency() == null || req.getCurrency().isBlank() ? "INR" : req.getCurrency());
        house.setMinStayNights(Math.max(1, req.getMinStayNights()));
        house.setMaxStayNights(req.getMaxStayNights());
        house.setInstantBook(req.isInstantBook());
        house.setCoverImageUrl(req.getCoverImageUrl());
    }

    private String amenitiesCsv(List<String> amenities) {
        return String.join(",", amenityService.normalizeAndRegister(amenities));
    }
}
