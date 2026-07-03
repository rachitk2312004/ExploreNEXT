package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.HotelUpsertRequest;
import com.explorenext.booking.dto.response.HotelResponse;
import com.explorenext.booking.dto.response.HotelRoomResponse;
import com.explorenext.booking.dto.response.PropertyImageResponse;
import com.explorenext.booking.entity.Hotel;
import com.explorenext.booking.entity.HotelRoom;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.ModerationAction;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.ModerationAuditService;
import com.explorenext.booking.repository.HotelRepository;
import com.explorenext.booking.repository.HotelRoomRepository;
import com.explorenext.booking.repository.PropertyImageRepository;
import com.explorenext.booking.repository.PropertyReviewRepository;
import com.explorenext.booking.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Hotel CRUD, ownership enforcement, partner submission, and admin moderation. */
@Service
@RequiredArgsConstructor
public class HotelService {
    public static final String PROPERTY_TYPE = "HOTEL";

    private final HotelRepository hotelRepository;
    private final HotelRoomRepository roomRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final AmenityService amenityService;
    private final HotelMapper mapper;
    private final ModerationAuditService moderationAuditService;

    // ── Partner CRUD ────────────────────────────────────────────────────────

    public List<HotelResponse> listForPartner(Partner partner) {
        return hotelRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId())
                .stream().map(this::buildResponse).collect(Collectors.toList());
    }

    public HotelResponse getForPartner(Partner partner, UUID hotelId) {
        return buildResponse(requireOwned(partner, hotelId));
    }

    @Transactional
    public HotelResponse create(Partner partner, HotelUpsertRequest req) {
        amenityService.requireValid(req.getAmenities());
        Hotel hotel = Hotel.builder()
                .partner(partner)
                .status(PropertyStatus.DRAFT)
                .build();
        apply(hotel, req);
        return buildResponse(hotelRepository.save(hotel));
    }

    @Transactional
    public HotelResponse update(Partner partner, UUID hotelId, HotelUpsertRequest req) {
        amenityService.requireValid(req.getAmenities());
        Hotel hotel = requireOwned(partner, hotelId);
        apply(hotel, req);
        // Editing an approved hotel sends it back to review.
        if (hotel.getStatus() == PropertyStatus.APPROVED) {
            hotel.setStatus(PropertyStatus.PENDING);
        }
        return buildResponse(hotelRepository.save(hotel));
    }

    @Transactional
    public void delete(Partner partner, UUID hotelId) {
        Hotel hotel = requireOwned(partner, hotelId);
        Instant now = Instant.now();
        hotel.setDeleted(true);
        hotel.setDeletedAt(now);
        hotelRepository.save(hotel);
        for (HotelRoom room : roomRepository.findByHotel_IdAndDeletedFalseOrderByCreatedAtAsc(hotelId)) {
            room.setDeleted(true);
            room.setDeletedAt(now);
            roomRepository.save(room);
        }
    }

    @Transactional
    public HotelResponse partnerUpdateStatus(Partner partner, UUID hotelId, PropertyStatus target) {
        Hotel hotel = requireOwned(partner, hotelId);
        PropertyStatus previous = hotel.getStatus();
        ModerationAction action;
        switch (target) {
            case PENDING -> {
                if (hotel.getStatus() != PropertyStatus.DRAFT && hotel.getStatus() != PropertyStatus.REJECTED) {
                    throw new BookingException("Only draft or rejected hotels can be submitted", HttpStatus.BAD_REQUEST);
                }
                if (roomRepository.countByHotel_IdAndActiveTrueAndDeletedFalse(hotelId) == 0) {
                    throw new BookingException("Add at least one room before submitting", HttpStatus.BAD_REQUEST);
                }
                hotel.setStatus(PropertyStatus.PENDING);
                action = ModerationAction.SUBMITTED;
            }
            case DRAFT -> {
                hotel.setStatus(PropertyStatus.DRAFT);
                action = ModerationAction.WITHDRAWN;
            }
            default -> throw new BookingException("Partners can only submit or withdraw a hotel", HttpStatus.FORBIDDEN);
        }
        Hotel saved = hotelRepository.save(hotel);
        moderationAuditService.record(PlatformEntityType.HOTEL, hotelId, previous.name(),
                saved.getStatus().name(), action, partner.getUserId(), null);
        return buildResponse(saved);
    }

    // ── Admin moderation ──────────────────────────────────────────────────────

    public com.explorenext.booking.dto.response.PageResponse<HotelResponse> adminList(PropertyStatus status, int page, int size) {
        org.springframework.data.domain.Pageable p = org.springframework.data.domain.PageRequest.of(page, Math.min(size, 100),
                org.springframework.data.domain.Sort.by("createdAt").descending());
        org.springframework.data.domain.Page<Hotel> hotels = status == null
                ? hotelRepository.findAll(p)
                : hotelRepository.findByStatusAndDeletedFalse(status, p);
        return com.explorenext.booking.dto.response.PageResponse.from(hotels.map(this::buildResponse));
    }

    public HotelResponse adminGet(UUID hotelId) {
        return buildResponse(requireHotel(hotelId));
    }

    @Transactional
    public HotelResponse adminModerate(UUID hotelId, PropertyStatus target, String note) {
        Hotel hotel = hotelRepository.findByIdAndDeletedFalse(hotelId)
                .orElseThrow(() -> new BookingException("Hotel not found", HttpStatus.NOT_FOUND));
        PropertyStatus previous = hotel.getStatus();
        ModerationAction action;
        switch (target) {
            case APPROVED -> {
                hotel.setStatus(PropertyStatus.APPROVED);
                action = ModerationAction.APPROVED;
            }
            case REJECTED -> {
                hotel.setStatus(PropertyStatus.REJECTED);
                action = ModerationAction.REJECTED;
            }
            case SUSPENDED -> {
                hotel.setStatus(PropertyStatus.SUSPENDED);
                action = ModerationAction.SUSPENDED;
            }
            default -> throw new BookingException("Unsupported moderation status", HttpStatus.BAD_REQUEST);
        }
        hotel.setModerationNote(note);
        Hotel saved = hotelRepository.save(hotel);
        moderationAuditService.record(PlatformEntityType.HOTEL, hotelId, previous.name(),
                saved.getStatus().name(), action, currentActor(), note);
        return buildResponse(saved);
    }

    @Transactional
    public HotelResponse adminRestore(UUID hotelId, String note) {
        Hotel hotel = hotelRepository.findByIdAndDeletedFalse(hotelId)
                .orElseThrow(() -> new BookingException("Hotel not found", HttpStatus.NOT_FOUND));
        if (hotel.getStatus() != PropertyStatus.SUSPENDED) {
            throw new BookingException("Only suspended hotels can be restored", HttpStatus.BAD_REQUEST);
        }
        PropertyStatus previous = hotel.getStatus();
        hotel.setStatus(PropertyStatus.APPROVED);
        hotel.setModerationNote(note);
        Hotel saved = hotelRepository.save(hotel);
        moderationAuditService.record(PlatformEntityType.HOTEL, hotelId, previous.name(),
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

    public Hotel requireOwned(Partner partner, UUID hotelId) {
        Hotel hotel = hotelRepository.findByIdAndDeletedFalse(hotelId)
                .orElseThrow(() -> new BookingException("Hotel not found", HttpStatus.NOT_FOUND));
        if (!hotel.getPartner().getId().equals(partner.getId())) {
            throw new BookingException("You do not own this hotel", HttpStatus.FORBIDDEN);
        }
        return hotel;
    }

    public Hotel requireHotel(UUID hotelId) {
        return hotelRepository.findByIdAndDeletedFalse(hotelId)
                .orElseThrow(() -> new BookingException("Hotel not found", HttpStatus.NOT_FOUND));
    }

    public HotelResponse buildResponse(Hotel hotel) {
        List<PropertyImage> images = imageRepository
                .findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(PropertyImageService.OWNER_HOTEL, hotel.getId());
        List<HotelRoomResponse> rooms = roomRepository
                .findByHotel_IdAndDeletedFalseOrderByCreatedAtAsc(hotel.getId())
                .stream()
                .map(r -> mapper.toRoom(r, imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                        PropertyImageService.OWNER_HOTEL_ROOM, r.getId())))
                .collect(Collectors.toList());
        Double avg = reviewRepository.averageRating(PROPERTY_TYPE, hotel.getId());
        long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(PROPERTY_TYPE, hotel.getId());
        return mapper.toHotel(hotel, images, rooms, avg, reviewCount);
    }

    public List<PropertyImageResponse> thumbnailFor(UUID hotelId) {
        return imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                        PropertyImageService.OWNER_HOTEL, hotelId)
                .stream().map(mapper::toImage).collect(Collectors.toList());
    }

    private void apply(Hotel hotel, HotelUpsertRequest req) {
        hotel.setName(req.getName());
        hotel.setDescription(req.getDescription());
        hotel.setStarRating(req.getStarRating());
        hotel.setAddressLine1(req.getAddressLine1());
        hotel.setCity(req.getCity());
        hotel.setState(req.getState());
        hotel.setCountry(req.getCountry() == null || req.getCountry().isBlank() ? "India" : req.getCountry());
        hotel.setPincode(req.getPincode());
        hotel.setLatitude(req.getLatitude());
        hotel.setLongitude(req.getLongitude());
        hotel.setMapsLink(req.getMapsLink());
        hotel.setContactNumber(req.getContactNumber());
        hotel.setContactEmail(req.getContactEmail());
        hotel.setWebsite(req.getWebsite());
        hotel.setGstNumber(req.getGstNumber());
        hotel.setPanNumber(req.getPanNumber());
        hotel.setCheckInTime(req.getCheckInTime());
        hotel.setCheckOutTime(req.getCheckOutTime());
        hotel.setCancellationPolicy(req.getCancellationPolicy());
        hotel.setPropertyRules(req.getPropertyRules());
        hotel.setAmenities(mapper.listToCsv(amenityService.normalizeAndRegister(req.getAmenities())));
        hotel.setLanguagesSpoken(mapper.listToCsv(req.getLanguages()));
        hotel.setLogoUrl(req.getLogoUrl());
        hotel.setCoverImageUrl(req.getCoverImageUrl());
    }
}
