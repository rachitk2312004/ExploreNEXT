package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.HouseSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.House;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.FeaturedListingService;
import com.explorenext.booking.repository.PropertyImageRepository;
import com.explorenext.booking.repository.PropertyReviewRepository;
import com.explorenext.booking.repository.HouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/** Guest-facing house search (filters + sort + pagination) and detail page. */
@Service
@RequiredArgsConstructor
public class HouseSearchService {
    private final HouseRepository houseRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final HouseService houseService;
    private final AmenityService amenityService;
    private final HouseAvailabilityService availabilityService;
    private final FeaturedListingService featuredListingService;
    private final HotelMapper hotelMapper;

    public PageResponse<HouseSummaryResponse> search(HouseSearchRequest req) {
        List<House> candidates = houseRepository
                .findByStatusAndDeletedFalse(PropertyStatus.APPROVED, Pageable.unpaged())
                .getContent();

        Map<UUID, Integer> featuredPriority = featuredListingService.activePriority(PlatformEntityType.HOUSE);

        Set<String> requiredAmenities = req.getAmenities() == null || req.getAmenities().isBlank()
                ? Set.of()
                : Arrays.stream(req.getAmenities().split(",")).map(s -> s.trim().toUpperCase())
                    .filter(s -> !s.isEmpty()).collect(Collectors.toSet());

        List<HouseSummaryResponse> results = new ArrayList<>();
        for (House house : candidates) {
            if (req.getCountry() != null && !req.getCountry().isBlank()
                    && !req.getCountry().equalsIgnoreCase(house.getCountry())) {
                continue;
            }
            if (req.getCity() != null && !req.getCity().isBlank()
                    && !req.getCity().equalsIgnoreCase(house.getCity())) {
                continue;
            }
            if (req.getPropertyType() != null && house.getHouseType() != req.getPropertyType()) {
                continue;
            }
            if (Boolean.TRUE.equals(req.getInstantBook()) && !house.isInstantBook()) {
                continue;
            }
            if (req.getGuests() != null && house.getMaxGuests() < req.getGuests()) {
                continue;
            }
            if (req.getMinBedrooms() != null && house.getBedrooms() < req.getMinBedrooms()) {
                continue;
            }
            if (req.getMinBathrooms() != null && house.getBathrooms() < req.getMinBathrooms()) {
                continue;
            }
            Set<String> houseAmenities = new HashSet<>(hotelMapper.csvToList(house.getAmenities()));
            if (!houseAmenities.containsAll(requiredAmenities)) {
                continue;
            }
            if (req.getMinPrice() != null && house.getBasePrice().compareTo(req.getMinPrice()) < 0) {
                continue;
            }
            if (req.getMaxPrice() != null && house.getBasePrice().compareTo(req.getMaxPrice()) > 0) {
                continue;
            }
            if (req.getCheckIn() != null && req.getCheckOut() != null && !available(house, req)) {
                continue;
            }
            Double avg = reviewRepository.averageRating(HouseService.PROPERTY_TYPE, house.getId());
            if (req.getMinRating() != null && (avg == null || avg < req.getMinRating())) {
                continue;
            }
            long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(
                    HouseService.PROPERTY_TYPE, house.getId());
            results.add(HouseSummaryResponse.builder()
                    .id(house.getId())
                    .name(house.getName())
                    .city(house.getCity())
                    .country(house.getCountry())
                    .houseType(house.getHouseType())
                    .thumbnailUrl(thumbnail(house.getId()))
                    .amenities(hotelMapper.csvToList(house.getAmenities()))
                    .bedrooms(house.getBedrooms())
                    .bathrooms(house.getBathrooms())
                    .beds(house.getBeds())
                    .maxGuests(house.getMaxGuests())
                    .startingPrice(house.getBasePrice())
                    .currency(house.getCurrency())
                    .averageRating(avg)
                    .reviewCount(reviewCount)
                    .featured(featuredPriority.containsKey(house.getId()))
                    .instantBook(house.isInstantBook())
                    .status(house.getStatus())
                    .distanceKm(distanceKm(req, house))
                    .createdAt(house.getCreatedAt())
                    .build());
        }

        sort(results, req.getSort(), featuredPriority);

        int total = results.size();
        int from = Math.min(req.getPage() * req.getSize(), total);
        int to = Math.min(from + req.getSize(), total);
        List<HouseSummaryResponse> pageContent = results.subList(from, to);
        int totalPages = req.getSize() == 0 ? 0 : (int) Math.ceil((double) total / req.getSize());
        return PageResponse.<HouseSummaryResponse>builder()
                .content(pageContent)
                .page(req.getPage())
                .size(req.getSize())
                .totalElements(total)
                .totalPages(totalPages)
                .last(to >= total)
                .build();
    }

    public HouseDetailResponse detail(UUID houseId) {
        House house = houseRepository.findByIdAndDeletedFalse(houseId)
                .orElseThrow(() -> new BookingException("Property not found", HttpStatus.NOT_FOUND));
        if (house.getStatus() != PropertyStatus.APPROVED) {
            throw new BookingException("Property is not available", HttpStatus.NOT_FOUND);
        }
        HouseResponse full = houseService.buildResponse(house);

        Set<String> keys = new HashSet<>(hotelMapper.csvToList(house.getAmenities()));
        List<AmenityResponse> amenities = amenityService.entities().stream()
                .filter(a -> keys.contains(a.getKey()))
                .map(hotelMapper::toAmenity)
                .collect(Collectors.toList());

        List<PropertyReviewResponse> recent = reviewRepository.findByPropertyTypeAndPropertyIdAndDeletedFalse(
                        HouseService.PROPERTY_TYPE, houseId,
                        PageRequest.of(0, 10, Sort.by("createdAt").descending()))
                .map(hotelMapper::toReview).getContent();

        return HouseDetailResponse.builder()
                .house(full)
                .images(full.getImages())
                .amenities(amenities)
                .averageRating(full.getAverageRating())
                .reviewCount(full.getReviewCount())
                .recentReviews(recent)
                .build();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean available(House house, HouseSearchRequest req) {
        try {
            availabilityService.ensureAvailable(house, req.getCheckIn(), req.getCheckOut());
            return true;
        } catch (BookingException e) {
            return false;
        }
    }

    private void sort(List<HouseSummaryResponse> list, String sort, Map<UUID, Integer> featuredPriority) {
        String s = sort == null ? "POPULARITY" : sort.toUpperCase();
        Comparator<HouseSummaryResponse> cmp = switch (s) {
            case "PRICE_ASC" -> Comparator.comparing(HouseSummaryResponse::getStartingPrice,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case "PRICE_DESC" -> Comparator.comparing(HouseSummaryResponse::getStartingPrice,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case "RATING" -> Comparator.comparing(h -> h.getAverageRating() == null ? 0d : h.getAverageRating(),
                    Comparator.reverseOrder());
            case "DISTANCE" -> Comparator.comparing(h -> h.getDistanceKm() == null ? Double.MAX_VALUE : h.getDistanceKm());
            case "NEWEST" -> Comparator.comparing(HouseSummaryResponse::getCreatedAt,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            default -> Comparator.comparingLong(HouseSummaryResponse::getReviewCount).reversed();
        };
        Comparator<HouseSummaryResponse> byFeatured = Comparator.comparingInt(
                (HouseSummaryResponse h) -> featuredPriority.getOrDefault(h.getId(), Integer.MIN_VALUE)).reversed();
        list.sort(byFeatured.thenComparing(cmp));
    }

    private String thumbnail(UUID houseId) {
        List<PropertyImage> images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_HOUSE, houseId);
        return images.stream().filter(PropertyImage::isThumbnail).map(PropertyImage::getUrl).findFirst()
                .orElseGet(() -> images.isEmpty() ? null : images.get(0).getUrl());
    }

    private Double distanceKm(HouseSearchRequest req, House house) {
        if (req.getLat() == null || req.getLng() == null || house.getLatitude() == null || house.getLongitude() == null) {
            return null;
        }
        double r = 6371.0;
        double dLat = Math.toRadians(house.getLatitude() - req.getLat());
        double dLng = Math.toRadians(house.getLongitude() - req.getLng());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(req.getLat())) * Math.cos(Math.toRadians(house.getLatitude()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
