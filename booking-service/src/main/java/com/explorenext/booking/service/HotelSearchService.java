package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.HotelSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.Amenity;
import com.explorenext.booking.entity.Hotel;
import com.explorenext.booking.entity.HotelRoom;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.exception.PremiumAccess;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.FeaturedListingService;
import com.explorenext.booking.security.SecurityUtils;
import com.explorenext.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/** Guest-facing hotel search (filters + sort + pagination) and detail page. */
@Service
@RequiredArgsConstructor
public class HotelSearchService {
    private final HotelRepository hotelRepository;
    private final HotelRoomRepository roomRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final HotelService hotelService;
    private final AmenityService amenityService;
    private final HotelAvailabilityService availabilityService;
    private final FeaturedListingService featuredListingService;
    private final HotelMapper mapper;

    public PageResponse<HotelSummaryResponse> search(HotelSearchRequest req) {
        if (usesAdvancedFilters(req) && !SecurityUtils.hasRole("SUBSCRIBED_USER")) {
            throw PremiumAccess.required();
        }
        List<Hotel> candidates = hotelRepository
                .search(PropertyStatus.APPROVED, blankToNull(req.getCity()), req.getMinStar(), Pageable.unpaged())
                .getContent();

        Map<UUID, Integer> featuredPriority = featuredListingService.activePriority(PlatformEntityType.HOTEL);

        Set<String> requiredAmenities = req.getAmenities() == null || req.getAmenities().isBlank()
                ? Set.of()
                : Arrays.stream(req.getAmenities().split(",")).map(s -> s.trim().toUpperCase())
                    .filter(s -> !s.isEmpty()).collect(Collectors.toSet());

        List<HotelSummaryResponse> results = new ArrayList<>();
        for (Hotel hotel : candidates) {
            if (req.getCountry() != null && !req.getCountry().isBlank()
                    && !req.getCountry().equalsIgnoreCase(hotel.getCountry())) {
                continue;
            }
            Set<String> hotelAmenities = new HashSet<>(mapper.csvToList(hotel.getAmenities()));
            if (!hotelAmenities.containsAll(requiredAmenities)) {
                continue;
            }
            List<HotelRoom> rooms = roomRepository.findByHotel_IdAndActiveTrueAndDeletedFalseOrderByCreatedAtAsc(hotel.getId())
                    .stream().filter(HotelRoom::isVisible).collect(Collectors.toList());
            if (rooms.isEmpty()) {
                continue;
            }
            if (req.getGuests() != null) {
                int guests = req.getGuests();
                rooms = rooms.stream().filter(r -> r.getMaxGuests() >= guests || req.getRooms() != null).collect(Collectors.toList());
                boolean fits = rooms.stream().anyMatch(r -> r.getMaxGuests() * (req.getRooms() == null ? 1 : req.getRooms()) >= guests);
                if (!fits) {
                    continue;
                }
            }
            int wantRooms = req.getRooms() == null ? 1 : req.getRooms();
            if (req.getCheckIn() != null && req.getCheckOut() != null) {
                rooms = rooms.stream().filter(r -> isAvailable(r, req, wantRooms)).collect(Collectors.toList());
                if (rooms.isEmpty()) {
                    continue;
                }
            }
            BigDecimal startingPrice = rooms.stream()
                    .map(HotelRoom::getBasePrice)
                    .filter(Objects::nonNull)
                    .min(Comparator.naturalOrder())
                    .orElse(null);
            if (startingPrice == null) {
                continue;
            }
            if (req.getMinPrice() != null && startingPrice.compareTo(req.getMinPrice()) < 0) {
                continue;
            }
            if (req.getMaxPrice() != null && startingPrice.compareTo(req.getMaxPrice()) > 0) {
                continue;
            }
            Double avg = reviewRepository.averageRating(HotelService.PROPERTY_TYPE, hotel.getId());
            long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(HotelService.PROPERTY_TYPE, hotel.getId());
            String thumb = thumbnail(hotel.getId());
            Double distance = distanceKm(req, hotel);
            results.add(HotelSummaryResponse.builder()
                    .id(hotel.getId())
                    .name(hotel.getName())
                    .city(hotel.getCity())
                    .country(hotel.getCountry())
                    .starRating(hotel.getStarRating())
                    .thumbnailUrl(thumb)
                    .amenities(mapper.csvToList(hotel.getAmenities()))
                    .startingPrice(startingPrice)
                    .currency(rooms.get(0).getCurrency())
                    .averageRating(avg)
                    .reviewCount(reviewCount)
                    .featured(featuredPriority.containsKey(hotel.getId()))
                    .status(hotel.getStatus())
                    .distanceKm(distance)
                    .createdAt(hotel.getCreatedAt())
                    .build());
        }

        sort(results, req.getSort(), featuredPriority);

        int total = results.size();
        int from = Math.min(req.getPage() * req.getSize(), total);
        int to = Math.min(from + req.getSize(), total);
        List<HotelSummaryResponse> pageContent = results.subList(from, to);
        int totalPages = req.getSize() == 0 ? 0 : (int) Math.ceil((double) total / req.getSize());
        return PageResponse.<HotelSummaryResponse>builder()
                .content(pageContent)
                .page(req.getPage())
                .size(req.getSize())
                .totalElements(total)
                .totalPages(totalPages)
                .last(to >= total)
                .build();
    }

    public HotelDetailResponse detail(UUID hotelId) {
        Hotel hotel = hotelRepository.findByIdAndDeletedFalse(hotelId)
                .orElseThrow(() -> new BookingException("Hotel not found", HttpStatus.NOT_FOUND));
        if (hotel.getStatus() != PropertyStatus.APPROVED) {
            throw new BookingException("Hotel is not available", HttpStatus.NOT_FOUND);
        }
        HotelResponse full = hotelService.buildResponse(hotel);
        // Guests only see visible, active rooms.
        List<HotelRoomResponse> visibleRooms = full.getRooms().stream()
                .filter(HotelRoomResponse::isVisible)
                .filter(HotelRoomResponse::isActive)
                .collect(Collectors.toList());

        Set<String> keys = new HashSet<>(mapper.csvToList(hotel.getAmenities()));
        List<AmenityResponse> amenities = amenityService.entities().stream()
                .filter(a -> keys.contains(a.getKey()))
                .map(mapper::toAmenity)
                .collect(Collectors.toList());

        List<PropertyReviewResponse> recent = reviewRepository.findByPropertyTypeAndPropertyIdAndDeletedFalse(
                        HotelService.PROPERTY_TYPE, hotelId, org.springframework.data.domain.PageRequest.of(0, 10,
                                org.springframework.data.domain.Sort.by("createdAt").descending()))
                .map(mapper::toReview).getContent();

        return HotelDetailResponse.builder()
                .hotel(full)
                .rooms(visibleRooms)
                .images(full.getImages())
                .amenities(amenities)
                .averageRating(full.getAverageRating())
                .reviewCount(full.getReviewCount())
                .recentReviews(recent)
                .build();
    }

    private boolean isAvailable(HotelRoom room, HotelSearchRequest req, int wantRooms) {
        try {
            availabilityService.ensureAvailable(room, req.getCheckIn(), req.getCheckOut(), wantRooms);
            return true;
        } catch (BookingException e) {
            return false;
        }
    }

    private void sort(List<HotelSummaryResponse> list, String sort, Map<UUID, Integer> featuredPriority) {
        String s = sort == null ? "POPULARITY" : sort.toUpperCase();
        Comparator<HotelSummaryResponse> cmp = switch (s) {
            case "PRICE_ASC" -> Comparator.comparing(HotelSummaryResponse::getStartingPrice,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case "PRICE_DESC" -> Comparator.comparing(HotelSummaryResponse::getStartingPrice,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case "RATING" -> Comparator.comparing(h -> h.getAverageRating() == null ? 0d : h.getAverageRating(),
                    Comparator.reverseOrder());
            case "DISTANCE" -> Comparator.comparing(h -> h.getDistanceKm() == null ? Double.MAX_VALUE : h.getDistanceKm());
            case "NEWEST" -> Comparator.comparing(HotelSummaryResponse::getCreatedAt,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            default -> Comparator.comparingLong(HotelSummaryResponse::getReviewCount).reversed();
        };
        // Featured listings first (higher priority earlier), then the chosen sort.
        Comparator<HotelSummaryResponse> byFeatured = Comparator.comparingInt(
                (HotelSummaryResponse h) -> featuredPriority.getOrDefault(h.getId(), Integer.MIN_VALUE)).reversed();
        list.sort(byFeatured.thenComparing(cmp));
    }

    private String thumbnail(UUID hotelId) {
        List<PropertyImage> images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_HOTEL, hotelId);
        return images.stream().filter(PropertyImage::isThumbnail).map(PropertyImage::getUrl).findFirst()
                .orElseGet(() -> images.isEmpty() ? null : images.get(0).getUrl());
    }

    private Double distanceKm(HotelSearchRequest req, Hotel hotel) {
        if (req.getLat() == null || req.getLng() == null || hotel.getLatitude() == null || hotel.getLongitude() == null) {
            return null;
        }
        double r = 6371.0;
        double dLat = Math.toRadians(hotel.getLatitude() - req.getLat());
        double dLng = Math.toRadians(hotel.getLongitude() - req.getLng());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(req.getLat())) * Math.cos(Math.toRadians(hotel.getLatitude()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private boolean usesAdvancedFilters(HotelSearchRequest req) {
        if (req.getMinPrice() != null || req.getMaxPrice() != null) {
            return true;
        }
        if (req.getMinStar() != null && req.getMinStar() > 0) {
            return true;
        }
        if (req.getAmenities() != null && !req.getAmenities().isBlank()) {
            return true;
        }
        String sort = req.getSort();
        return sort != null && !sort.isBlank() && !"POPULARITY".equalsIgnoreCase(sort);
    }
}
