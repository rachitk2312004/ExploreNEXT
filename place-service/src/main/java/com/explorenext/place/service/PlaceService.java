package com.explorenext.place.service;

import com.explorenext.place.dto.request.*;
import com.explorenext.place.dto.response.*;
import com.explorenext.place.entity.*;
import com.explorenext.place.enums.*;
import com.explorenext.place.exception.PlaceException;
import com.explorenext.place.mapper.PlaceMapper;
import com.explorenext.place.repository.*;
import com.explorenext.place.util.SlugUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlaceService {

    private final PlaceRepository placeRepository;
    private final CategoryRepository categoryRepository;
    private final PlaceMapper placeMapper;
    private final PlaceSearchService searchService;
    private final ReviewRepository reviewRepository;
    private final ModerationLogRepository moderationLogRepository;

    @Transactional(readOnly = true)
    public PlaceDetailResponse getBySlug(String slug, Double userLat, Double userLng) {
        Place place = placeRepository.findApprovedBySlugWithDetails(slug)
                .orElseThrow(() -> new PlaceException("Place not found", HttpStatus.NOT_FOUND));
        var reviews = reviewRepository.findByPlaceIdAndStatusAndDeletedFalse(
                place.getId(), ModerationStatus.APPROVED, PageRequest.of(0, 10))
                .map(r -> placeMapper.toReview(r)).getContent();
        var nearbyReq = new PlaceSearchRequest();
        nearbyReq.setLat(userLat != null ? userLat : place.getLatitude());
        nearbyReq.setLng(userLng != null ? userLng : place.getLongitude());
        nearbyReq.setRadiusKm(25.0);
        nearbyReq.setSize(6);
        var nearby = searchService.search(nearbyReq).getContent().stream()
                .filter(c -> !c.getId().equals(place.getId())).limit(5).toList();
        var similar = nearby;
        return placeMapper.toDetail(place, similar, nearby, reviews);
    }

    @Transactional
    public PlaceDetailResponse createAdmin(CreatePlaceRequest req) {
        Place place = buildPlace(req, PlaceSource.ADMIN, null);
        place.setStatus(PlaceStatus.APPROVED);
        place.setVerified(true);
        place = placeRepository.save(place);
        return getBySlug(place.getSlug(), null, null);
    }

    @Transactional(readOnly = true)
    public Page<PlaceCardResponse> listAdmin(PlaceStatus status, Pageable pageable) {
        Page<Place> page = status != null
                ? placeRepository.findByStatusAndDeletedFalse(status, pageable)
                : placeRepository.findByDeletedFalse(pageable);
        return page.map(p -> placeMapper.toCard(p, null));
    }

    @Transactional
    public PlaceDetailResponse updateAdmin(UUID placeId, CreatePlaceRequest req) {
        Place place = placeRepository.findById(placeId)
                .orElseThrow(() -> new PlaceException("Place not found", HttpStatus.NOT_FOUND));
        if (place.isDeleted()) {
            throw new PlaceException("Place not found", HttpStatus.NOT_FOUND);
        }
        applyPlaceFields(place, req);
        place = placeRepository.save(place);
        return getBySlug(place.getSlug(), null, null);
    }

    @Transactional
    public PlaceCardResponse submit(SubmitPlaceRequest req, UUID userId, boolean isPremium) {
        if (!isPremium) {
            throw new PlaceException("Premium subscription required to submit places", HttpStatus.FORBIDDEN);
        }
        CreatePlaceRequest full = mapSubmit(req);
        Place place = buildPlace(full, PlaceSource.USER, userId);
        place.setStatus(PlaceStatus.PENDING);
        place = placeRepository.save(place);
        return placeMapper.toCard(place, null);
    }

    @Transactional
    public PlaceCardResponse moderate(UUID placeId, ModeratePlaceRequest req, UUID adminId) {
        Place place = placeRepository.findById(placeId)
                .orElseThrow(() -> new PlaceException("Place not found", HttpStatus.NOT_FOUND));
        String prev = place.getStatus().name();
        if (req.isApproved()) {
            place.setStatus(PlaceStatus.APPROVED);
            place.setVerified(req.isVerify());
            place.setRejectionReason(null);
        } else {
            place.setStatus(PlaceStatus.REJECTED);
            place.setRejectionReason(req.getRejectionReason());
        }
        placeRepository.save(place);
        moderationLogRepository.save(ModerationLog.builder()
                .entityType("PLACE").entityId(placeId).action("MODERATE")
                .performedBy(adminId).reason(req.getRejectionReason())
                .previousStatus(prev).newStatus(place.getStatus().name()).build());
        return placeMapper.toCard(place, null);
    }

    @Transactional
    public void softDelete(UUID placeId) {
        Place place = placeRepository.findById(placeId)
                .orElseThrow(() -> new PlaceException("Place not found", HttpStatus.NOT_FOUND));
        place.setDeleted(true);
        place.setDeletedAt(java.time.Instant.now());
        placeRepository.save(place);
    }

    private void applyPlaceFields(Place place, CreatePlaceRequest req) {
        place.setName(req.getName());
        place.setShortDescription(req.getShortDescription());
        place.setFullDescription(req.getFullDescription());
        place.setAddress(req.getAddress());
        place.setLandmark(req.getLandmark());
        place.setCity(req.getCity());
        place.setDistrict(req.getDistrict());
        place.setState(req.getState());
        place.setCountry(req.getCountry());
        place.setPostalCode(req.getPostalCode());
        place.setLatitude(req.getLatitude());
        place.setLongitude(req.getLongitude());
        place.setGoogleMapsLink(req.getGoogleMapsLink());
        place.setWebsiteUrl(req.getWebsiteUrl());
        place.setContactNumber(req.getContactNumber());
        place.setFamilyFriendly(req.isFamilyFriendly());
        place.setAdventureLevel(req.getAdventureLevel());
        place.getCategories().clear();
        place.getCategories().addAll(resolveCategories(req.getCategoryIds()));
        if (req.getTiming() != null) {
            if (place.getTiming() == null) {
                place.setTiming(mapTiming(req.getTiming(), place));
            } else {
                var t = place.getTiming();
                t.setOpeningTime(parseTime(req.getTiming().getOpeningTime()));
                t.setClosingTime(parseTime(req.getTiming().getClosingTime()));
                t.setClosedDays(req.getTiming().getClosedDays());
                t.setBestVisitTime(req.getTiming().getBestVisitTime());
                t.setRecommendedDuration(req.getTiming().getRecommendedDuration());
            }
        }
        if (req.getTicket() != null) {
            if (place.getTicket() == null) {
                place.setTicket(mapTicket(req.getTicket(), place));
            } else {
                var tk = place.getTicket();
                tk.setFreeEntry(req.getTicket().isFreeEntry());
                tk.setCurrency(req.getTicket().getCurrency());
                tk.setAdultPrice(req.getTicket().getAdultPrice());
                tk.setChildPrice(req.getTicket().getChildPrice());
                tk.setForeignTouristPrice(req.getTicket().getForeignTouristPrice());
            }
        }
    }

    private Place buildPlace(CreatePlaceRequest req, PlaceSource source, UUID userId) {
        String slug = SlugUtils.toSlug(req.getName() + "-" + req.getCity());
        Set<Category> categories = resolveCategories(req.getCategoryIds());
        Place place = Place.builder()
                .name(req.getName()).slug(slug)
                .shortDescription(req.getShortDescription()).fullDescription(req.getFullDescription())
                .address(req.getAddress()).landmark(req.getLandmark())
                .city(req.getCity()).district(req.getDistrict()).state(req.getState())
                .country(req.getCountry()).postalCode(req.getPostalCode())
                .latitude(req.getLatitude()).longitude(req.getLongitude())
                .googleMapsLink(req.getGoogleMapsLink()).websiteUrl(req.getWebsiteUrl())
                .contactNumber(req.getContactNumber())
                .source(source).submittedByUserId(userId)
                .familyFriendly(req.isFamilyFriendly()).adventureLevel(req.getAdventureLevel())
                .categories(categories).build();
        if (req.getTiming() != null) place.setTiming(mapTiming(req.getTiming(), place));
        if (req.getTicket() != null) place.setTicket(mapTicket(req.getTicket(), place));
        if (req.getRestriction() != null) place.setRestriction(mapRestriction(req.getRestriction(), place));
        return place;
    }

    private Set<Category> resolveCategories(List<UUID> ids) {
        return ids.stream().map(id -> categoryRepository.findById(id)
                .orElseThrow(() -> new PlaceException("Category not found: " + id, HttpStatus.BAD_REQUEST)))
                .collect(Collectors.toSet());
    }

    private CreatePlaceRequest mapSubmit(SubmitPlaceRequest s) {
        CreatePlaceRequest c = new CreatePlaceRequest();
        c.setName(s.getName());
        c.setShortDescription(s.getShortDescription());
        c.setFullDescription(s.getFullDescription());
        c.setCity(s.getCity());
        c.setState(s.getState());
        c.setLatitude(s.getLatitude());
        c.setLongitude(s.getLongitude());
        c.setCategoryIds(s.getCategoryIds());
        c.setTiming(s.getTiming());
        c.setTicket(s.getTicket());
        c.setCountry("India");
        return c;
    }

    private PlaceTiming mapTiming(CreatePlaceRequest.TimingRequest t, Place place) {
        return PlaceTiming.builder().place(place)
                .openingTime(parseTime(t.getOpeningTime())).closingTime(parseTime(t.getClosingTime()))
                .closedDays(t.getClosedDays()).bestVisitTime(t.getBestVisitTime())
                .recommendedDuration(t.getRecommendedDuration()).build();
    }

    private PlaceTicket mapTicket(CreatePlaceRequest.TicketRequest t, Place place) {
        return PlaceTicket.builder().place(place).freeEntry(t.isFreeEntry()).currency(t.getCurrency())
                .adultPrice(t.getAdultPrice()).childPrice(t.getChildPrice())
                .foreignTouristPrice(t.getForeignTouristPrice()).build();
    }

    private PlaceRestriction mapRestriction(CreatePlaceRequest.RestrictionRequest r, Place place) {
        return PlaceRestriction.builder().place(place).minAge(r.getMinAge()).maxAge(r.getMaxAge())
                .genderRestriction(r.getGenderRestriction()).petsAllowed(r.getPetsAllowed())
                .accessibilityInfo(r.getAccessibilityInfo()).build();
    }

    private LocalTime parseTime(String t) {
        if (t == null || t.isBlank()) return null;
        return LocalTime.parse(t.length() == 5 ? t : t.substring(0, 5));
    }
}
