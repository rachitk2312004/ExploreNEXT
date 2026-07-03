package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.HostelUpsertRequest;
import com.explorenext.booking.dto.response.HostelDormResponse;
import com.explorenext.booking.dto.response.HostelPrivateRoomResponse;
import com.explorenext.booking.dto.response.HostelResponse;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.HostelGenderPolicy;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.ModerationAction;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.ModerationAuditService;
import com.explorenext.booking.repository.*;
import com.explorenext.booking.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Hostel CRUD, ownership enforcement, partner submission, and admin moderation. */
@Service
@RequiredArgsConstructor
public class HostelService {
    public static final String PROPERTY_TYPE = "HOSTEL";

    private final HostelRepository hostelRepository;
    private final HostelDormRepository dormRepository;
    private final HostelBedRepository bedRepository;
    private final HostelPrivateRoomRepository privateRoomRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final AmenityService amenityService;
    private final HostelMapper mapper;
    private final ModerationAuditService moderationAuditService;

    // ── Partner CRUD ────────────────────────────────────────────────────────

    public List<HostelResponse> listForPartner(Partner partner) {
        return hostelRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId())
                .stream().map(this::buildResponse).collect(Collectors.toList());
    }

    public HostelResponse getForPartner(Partner partner, UUID hostelId) {
        return buildResponse(requireOwned(partner, hostelId));
    }

    @Transactional
    public HostelResponse create(Partner partner, HostelUpsertRequest req) {
        amenityService.requireValid(req.getAmenities());
        Hostel hostel = Hostel.builder()
                .partner(partner)
                .status(PropertyStatus.DRAFT)
                .genderPolicy(HostelGenderPolicy.MIXED)
                .build();
        apply(hostel, req);
        return buildResponse(hostelRepository.save(hostel));
    }

    @Transactional
    public HostelResponse update(Partner partner, UUID hostelId, HostelUpsertRequest req) {
        amenityService.requireValid(req.getAmenities());
        Hostel hostel = requireOwned(partner, hostelId);
        apply(hostel, req);
        if (hostel.getStatus() == PropertyStatus.APPROVED) {
            hostel.setStatus(PropertyStatus.PENDING);
        }
        return buildResponse(hostelRepository.save(hostel));
    }

    @Transactional
    public void delete(Partner partner, UUID hostelId) {
        Hostel hostel = requireOwned(partner, hostelId);
        Instant now = Instant.now();
        hostel.setDeleted(true);
        hostel.setDeletedAt(now);
        hostelRepository.save(hostel);
        for (HostelDorm dorm : dormRepository.findByHostel_IdAndDeletedFalseOrderByCreatedAtAsc(hostelId)) {
            for (HostelBed bed : bedRepository.findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(dorm.getId())) {
                bed.setDeleted(true);
                bed.setDeletedAt(now);
                bedRepository.save(bed);
            }
            dorm.setDeleted(true);
            dorm.setDeletedAt(now);
            dormRepository.save(dorm);
        }
        for (HostelPrivateRoom room : privateRoomRepository.findByHostel_IdAndDeletedFalseOrderByCreatedAtAsc(hostelId)) {
            room.setDeleted(true);
            room.setDeletedAt(now);
            privateRoomRepository.save(room);
        }
    }

    @Transactional
    public HostelResponse partnerUpdateStatus(Partner partner, UUID hostelId, PropertyStatus target) {
        Hostel hostel = requireOwned(partner, hostelId);
        PropertyStatus previous = hostel.getStatus();
        ModerationAction action;
        switch (target) {
            case PENDING -> {
                if (hostel.getStatus() != PropertyStatus.DRAFT && hostel.getStatus() != PropertyStatus.REJECTED) {
                    throw new BookingException("Only draft or rejected hostels can be submitted", HttpStatus.BAD_REQUEST);
                }
                if (!hasBookableInventory(hostelId)) {
                    throw new BookingException("Add at least one dorm with beds or a private room before submitting",
                            HttpStatus.BAD_REQUEST);
                }
                hostel.setStatus(PropertyStatus.PENDING);
                action = ModerationAction.SUBMITTED;
            }
            case DRAFT -> {
                hostel.setStatus(PropertyStatus.DRAFT);
                action = ModerationAction.WITHDRAWN;
            }
            default -> throw new BookingException("Partners can only submit or withdraw a hostel", HttpStatus.FORBIDDEN);
        }
        Hostel saved = hostelRepository.save(hostel);
        moderationAuditService.record(PlatformEntityType.HOSTEL, hostelId, previous.name(),
                saved.getStatus().name(), action, partner.getUserId(), null);
        return buildResponse(saved);
    }

    private boolean hasBookableInventory(UUID hostelId) {
        boolean dormWithBeds = dormRepository.findByHostel_IdAndDeletedFalseOrderByCreatedAtAsc(hostelId).stream()
                .anyMatch(d -> bedRepository.countByDorm_IdAndDeletedFalse(d.getId()) > 0);
        boolean hasPrivate = !privateRoomRepository.findByHostel_IdAndDeletedFalseOrderByCreatedAtAsc(hostelId).isEmpty();
        return dormWithBeds || hasPrivate;
    }

    // ── Admin moderation ──────────────────────────────────────────────────────

    public PageResponse<HostelResponse> adminList(PropertyStatus status, int page, int size) {
        Pageable p = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        Page<Hostel> hostels = status == null
                ? hostelRepository.findAll(p)
                : hostelRepository.findByStatusAndDeletedFalse(status, p);
        return PageResponse.from(hostels.map(this::buildResponse));
    }

    public HostelResponse adminGet(UUID hostelId) {
        return buildResponse(requireHostel(hostelId));
    }

    @Transactional
    public HostelResponse adminModerate(UUID hostelId, PropertyStatus target, String note) {
        Hostel hostel = hostelRepository.findByIdAndDeletedFalse(hostelId)
                .orElseThrow(() -> new BookingException("Hostel not found", HttpStatus.NOT_FOUND));
        PropertyStatus previous = hostel.getStatus();
        ModerationAction action;
        switch (target) {
            case APPROVED -> {
                hostel.setStatus(PropertyStatus.APPROVED);
                action = ModerationAction.APPROVED;
            }
            case REJECTED -> {
                hostel.setStatus(PropertyStatus.REJECTED);
                action = ModerationAction.REJECTED;
            }
            case SUSPENDED -> {
                hostel.setStatus(PropertyStatus.SUSPENDED);
                action = ModerationAction.SUSPENDED;
            }
            default -> throw new BookingException("Unsupported moderation status", HttpStatus.BAD_REQUEST);
        }
        hostel.setModerationNote(note);
        Hostel saved = hostelRepository.save(hostel);
        moderationAuditService.record(PlatformEntityType.HOSTEL, hostelId, previous.name(),
                saved.getStatus().name(), action, currentActor(), note);
        return buildResponse(saved);
    }

    @Transactional
    public HostelResponse adminRestore(UUID hostelId, String note) {
        Hostel hostel = hostelRepository.findByIdAndDeletedFalse(hostelId)
                .orElseThrow(() -> new BookingException("Hostel not found", HttpStatus.NOT_FOUND));
        if (hostel.getStatus() != PropertyStatus.SUSPENDED) {
            throw new BookingException("Only suspended hostels can be restored", HttpStatus.BAD_REQUEST);
        }
        PropertyStatus previous = hostel.getStatus();
        hostel.setStatus(PropertyStatus.APPROVED);
        hostel.setModerationNote(note);
        Hostel saved = hostelRepository.save(hostel);
        moderationAuditService.record(PlatformEntityType.HOSTEL, hostelId, previous.name(),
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

    public Hostel requireOwned(Partner partner, UUID hostelId) {
        Hostel hostel = hostelRepository.findByIdAndDeletedFalse(hostelId)
                .orElseThrow(() -> new BookingException("Hostel not found", HttpStatus.NOT_FOUND));
        if (!hostel.getPartner().getId().equals(partner.getId())) {
            throw new BookingException("You do not own this hostel", HttpStatus.FORBIDDEN);
        }
        return hostel;
    }

    public Hostel requireHostel(UUID hostelId) {
        return hostelRepository.findByIdAndDeletedFalse(hostelId)
                .orElseThrow(() -> new BookingException("Hostel not found", HttpStatus.NOT_FOUND));
    }

    public List<HostelDormResponse> dormResponses(UUID hostelId) {
        return dormRepository.findByHostel_IdAndDeletedFalseOrderByCreatedAtAsc(hostelId).stream()
                .map(d -> mapper.toDorm(d, bedRepository.findByDorm_IdAndDeletedFalseOrderByCreatedAtAsc(d.getId())))
                .collect(Collectors.toList());
    }

    public List<HostelPrivateRoomResponse> privateRoomResponses(UUID hostelId) {
        return privateRoomRepository.findByHostel_IdAndDeletedFalseOrderByCreatedAtAsc(hostelId).stream()
                .map(r -> mapper.toPrivateRoom(r, imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                        PropertyImageService.OWNER_HOSTEL_PRIVATE_ROOM, r.getId())))
                .collect(Collectors.toList());
    }

    public HostelResponse buildResponse(Hostel hostel) {
        List<PropertyImage> images = imageRepository
                .findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(PropertyImageService.OWNER_HOSTEL, hostel.getId());
        List<HostelDormResponse> dorms = dormResponses(hostel.getId());
        List<HostelPrivateRoomResponse> privateRooms = privateRoomResponses(hostel.getId());
        Double avg = reviewRepository.averageRating(PROPERTY_TYPE, hostel.getId());
        long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(PROPERTY_TYPE, hostel.getId());
        return mapper.toHostel(hostel, images, dorms, privateRooms, avg, reviewCount);
    }

    private void apply(Hostel hostel, HostelUpsertRequest req) {
        hostel.setName(req.getName());
        hostel.setDescription(req.getDescription());
        if (req.getGenderPolicy() != null) {
            hostel.setGenderPolicy(req.getGenderPolicy());
        }
        hostel.setAddressLine1(req.getAddressLine1());
        hostel.setCity(req.getCity());
        hostel.setState(req.getState());
        hostel.setCountry(req.getCountry() == null || req.getCountry().isBlank() ? "India" : req.getCountry());
        hostel.setPincode(req.getPincode());
        hostel.setLatitude(req.getLatitude());
        hostel.setLongitude(req.getLongitude());
        hostel.setMapsLink(req.getMapsLink());
        hostel.setContactNumber(req.getContactNumber());
        hostel.setContactEmail(req.getContactEmail());
        hostel.setReceptionHours(req.getReceptionHours());
        hostel.setCheckInTime(req.getCheckInTime());
        hostel.setCheckOutTime(req.getCheckOutTime());
        hostel.setCancellationPolicy(req.getCancellationPolicy());
        hostel.setHouseRules(req.getHouseRules());
        hostel.setAmenities(hostelAmenitiesCsv(req.getAmenities()));
        hostel.setCoverImageUrl(req.getCoverImageUrl());
    }

    private String hostelAmenitiesCsv(List<String> amenities) {
        return amenityService.normalizeAndRegister(amenities).stream().collect(Collectors.joining(","));
    }
}
