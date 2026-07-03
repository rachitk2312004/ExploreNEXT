package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.HostelSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.Hostel;
import com.explorenext.booking.entity.HostelDorm;
import com.explorenext.booking.entity.HostelPrivateRoom;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.enums.HostelGenderPolicy;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.FeaturedListingService;
import com.explorenext.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/** Guest-facing hostel search (filters + sort + pagination) and detail page. */
@Service
@RequiredArgsConstructor
public class HostelSearchService {
    private final HostelRepository hostelRepository;
    private final HostelDormRepository dormRepository;
    private final HostelBedRepository bedRepository;
    private final HostelPrivateRoomRepository privateRoomRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final HostelService hostelService;
    private final AmenityService amenityService;
    private final HostelAvailabilityService availabilityService;
    private final FeaturedListingService featuredListingService;
    private final HostelMapper mapper;
    private final HotelMapper hotelMapper;

    public PageResponse<HostelSummaryResponse> search(HostelSearchRequest req) {
        List<Hostel> candidates = hostelRepository
                .findByStatusAndDeletedFalse(PropertyStatus.APPROVED, Pageable.unpaged())
                .getContent();

        Map<UUID, Integer> featuredPriority = featuredListingService.activePriority(PlatformEntityType.HOSTEL);

        Set<String> requiredAmenities = req.getAmenities() == null || req.getAmenities().isBlank()
                ? Set.of()
                : Arrays.stream(req.getAmenities().split(",")).map(s -> s.trim().toUpperCase())
                    .filter(s -> !s.isEmpty()).collect(Collectors.toSet());

        List<HostelSummaryResponse> results = new ArrayList<>();
        for (Hostel hostel : candidates) {
            if (req.getCountry() != null && !req.getCountry().isBlank()
                    && !req.getCountry().equalsIgnoreCase(hostel.getCountry())) {
                continue;
            }
            if (req.getCity() != null && !req.getCity().isBlank()
                    && !req.getCity().equalsIgnoreCase(hostel.getCity())) {
                continue;
            }
            Set<String> hostelAmenities = new HashSet<>(hotelMapper.csvToList(hostel.getAmenities()));
            if (!hostelAmenities.containsAll(requiredAmenities)) {
                continue;
            }

            List<HostelDorm> dorms = dormRepository.findByHostel_IdAndActiveTrueAndDeletedFalseOrderByCreatedAtAsc(hostel.getId())
                    .stream().filter(HostelDorm::isVisible)
                    .filter(d -> bedRepository.countByDorm_IdAndDeletedFalse(d.getId()) > 0)
                    .collect(Collectors.toList());
            List<HostelPrivateRoom> rooms = privateRoomRepository
                    .findByHostel_IdAndActiveTrueAndDeletedFalseOrderByCreatedAtAsc(hostel.getId())
                    .stream().filter(HostelPrivateRoom::isVisible).collect(Collectors.toList());
            if (dorms.isEmpty() && rooms.isEmpty()) {
                continue;
            }

            if (Boolean.TRUE.equals(req.getDorm()) && dorms.isEmpty()) {
                continue;
            }
            if (Boolean.TRUE.equals(req.getPrivateRoom()) && rooms.isEmpty()) {
                continue;
            }
            if (req.getGender() != null) {
                boolean genderMatch = dorms.stream().anyMatch(d -> d.getGenderPolicy() == req.getGender()
                        || d.getGenderPolicy() == HostelGenderPolicy.MIXED) || !rooms.isEmpty();
                if (!genderMatch) {
                    continue;
                }
            }
            if (req.getGuests() != null && req.getGuests() > 1) {
                boolean roomFits = rooms.stream().anyMatch(r -> r.getMaxGuests() >= req.getGuests());
                boolean dormFits = !dorms.isEmpty(); // multiple beds accommodate a group
                if (!roomFits && !dormFits) {
                    continue;
                }
            }

            if (req.getCheckIn() != null && req.getCheckOut() != null) {
                boolean dormAvail = dorms.stream().anyMatch(d -> openBeds(d, req) >= 1);
                boolean roomAvail = rooms.stream().anyMatch(r -> privateAvailable(r, req));
                if (!dormAvail && !roomAvail) {
                    continue;
                }
            }

            BigDecimal startingPrice = startingPrice(dorms, rooms);
            if (startingPrice == null) {
                continue;
            }
            if (req.getMinPrice() != null && startingPrice.compareTo(req.getMinPrice()) < 0) {
                continue;
            }
            if (req.getMaxPrice() != null && startingPrice.compareTo(req.getMaxPrice()) > 0) {
                continue;
            }
            Double avg = reviewRepository.averageRating(HostelService.PROPERTY_TYPE, hostel.getId());
            if (req.getMinRating() != null && (avg == null || avg < req.getMinRating())) {
                continue;
            }
            long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(
                    HostelService.PROPERTY_TYPE, hostel.getId());
            results.add(HostelSummaryResponse.builder()
                    .id(hostel.getId())
                    .name(hostel.getName())
                    .city(hostel.getCity())
                    .country(hostel.getCountry())
                    .genderPolicy(hostel.getGenderPolicy())
                    .thumbnailUrl(thumbnail(hostel.getId()))
                    .amenities(hotelMapper.csvToList(hostel.getAmenities()))
                    .startingPrice(startingPrice)
                    .currency(currencyOf(dorms, rooms))
                    .averageRating(avg)
                    .reviewCount(reviewCount)
                    .featured(featuredPriority.containsKey(hostel.getId()))
                    .hasDorms(!dorms.isEmpty())
                    .hasPrivateRooms(!rooms.isEmpty())
                    .status(hostel.getStatus())
                    .distanceKm(distanceKm(req, hostel))
                    .createdAt(hostel.getCreatedAt())
                    .build());
        }

        sort(results, req.getSort(), featuredPriority);

        int total = results.size();
        int from = Math.min(req.getPage() * req.getSize(), total);
        int to = Math.min(from + req.getSize(), total);
        List<HostelSummaryResponse> pageContent = results.subList(from, to);
        int totalPages = req.getSize() == 0 ? 0 : (int) Math.ceil((double) total / req.getSize());
        return PageResponse.<HostelSummaryResponse>builder()
                .content(pageContent)
                .page(req.getPage())
                .size(req.getSize())
                .totalElements(total)
                .totalPages(totalPages)
                .last(to >= total)
                .build();
    }

    public HostelDetailResponse detail(UUID hostelId) {
        Hostel hostel = hostelRepository.findByIdAndDeletedFalse(hostelId)
                .orElseThrow(() -> new BookingException("Hostel not found", HttpStatus.NOT_FOUND));
        if (hostel.getStatus() != PropertyStatus.APPROVED) {
            throw new BookingException("Hostel is not available", HttpStatus.NOT_FOUND);
        }
        HostelResponse full = hostelService.buildResponse(hostel);
        List<HostelDormResponse> visibleDorms = full.getDorms().stream()
                .filter(HostelDormResponse::isVisible).filter(HostelDormResponse::isActive)
                .collect(Collectors.toList());
        List<HostelPrivateRoomResponse> visibleRooms = full.getPrivateRooms().stream()
                .filter(HostelPrivateRoomResponse::isVisible).filter(HostelPrivateRoomResponse::isActive)
                .collect(Collectors.toList());

        Set<String> keys = new HashSet<>(hotelMapper.csvToList(hostel.getAmenities()));
        List<AmenityResponse> amenities = amenityService.entities().stream()
                .filter(a -> keys.contains(a.getKey()))
                .map(hotelMapper::toAmenity)
                .collect(Collectors.toList());

        List<PropertyReviewResponse> recent = reviewRepository.findByPropertyTypeAndPropertyIdAndDeletedFalse(
                        HostelService.PROPERTY_TYPE, hostelId, org.springframework.data.domain.PageRequest.of(0, 10,
                                org.springframework.data.domain.Sort.by("createdAt").descending()))
                .map(hotelMapper::toReview).getContent();

        return HostelDetailResponse.builder()
                .hostel(full)
                .dorms(visibleDorms)
                .privateRooms(visibleRooms)
                .images(full.getImages())
                .amenities(amenities)
                .averageRating(full.getAverageRating())
                .reviewCount(full.getReviewCount())
                .recentReviews(recent)
                .build();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private int openBeds(HostelDorm dorm, HostelSearchRequest req) {
        try {
            return availabilityService.openBedCount(dorm, req.getCheckIn(), req.getCheckOut());
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private boolean privateAvailable(HostelPrivateRoom room, HostelSearchRequest req) {
        try {
            availabilityService.ensurePrivateRoomAvailable(room, req.getCheckIn(), req.getCheckOut(), 1);
            return true;
        } catch (BookingException e) {
            return false;
        }
    }

    private BigDecimal startingPrice(List<HostelDorm> dorms, List<HostelPrivateRoom> rooms) {
        BigDecimal min = null;
        for (HostelDorm d : dorms) {
            min = min(min, d.getPricePerBed());
        }
        for (HostelPrivateRoom r : rooms) {
            min = min(min, r.getBasePrice());
        }
        return min;
    }

    private BigDecimal min(BigDecimal a, BigDecimal b) {
        if (b == null) {
            return a;
        }
        return a == null ? b : (a.compareTo(b) <= 0 ? a : b);
    }

    private String currencyOf(List<HostelDorm> dorms, List<HostelPrivateRoom> rooms) {
        if (!dorms.isEmpty()) {
            return dorms.get(0).getCurrency();
        }
        if (!rooms.isEmpty()) {
            return rooms.get(0).getCurrency();
        }
        return "INR";
    }

    private void sort(List<HostelSummaryResponse> list, String sort, Map<UUID, Integer> featuredPriority) {
        String s = sort == null ? "POPULARITY" : sort.toUpperCase();
        Comparator<HostelSummaryResponse> cmp = switch (s) {
            case "PRICE_ASC" -> Comparator.comparing(HostelSummaryResponse::getStartingPrice,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case "PRICE_DESC" -> Comparator.comparing(HostelSummaryResponse::getStartingPrice,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case "RATING" -> Comparator.comparing(h -> h.getAverageRating() == null ? 0d : h.getAverageRating(),
                    Comparator.reverseOrder());
            case "DISTANCE" -> Comparator.comparing(h -> h.getDistanceKm() == null ? Double.MAX_VALUE : h.getDistanceKm());
            case "NEWEST" -> Comparator.comparing(HostelSummaryResponse::getCreatedAt,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            default -> Comparator.comparingLong(HostelSummaryResponse::getReviewCount).reversed();
        };
        Comparator<HostelSummaryResponse> byFeatured = Comparator.comparingInt(
                (HostelSummaryResponse h) -> featuredPriority.getOrDefault(h.getId(), Integer.MIN_VALUE)).reversed();
        list.sort(byFeatured.thenComparing(cmp));
    }

    private String thumbnail(UUID hostelId) {
        List<PropertyImage> images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_HOSTEL, hostelId);
        return images.stream().filter(PropertyImage::isThumbnail).map(PropertyImage::getUrl).findFirst()
                .orElseGet(() -> images.isEmpty() ? null : images.get(0).getUrl());
    }

    private Double distanceKm(HostelSearchRequest req, Hostel hostel) {
        if (req.getLat() == null || req.getLng() == null || hostel.getLatitude() == null || hostel.getLongitude() == null) {
            return null;
        }
        double r = 6371.0;
        double dLat = Math.toRadians(hostel.getLatitude() - req.getLat());
        double dLng = Math.toRadians(hostel.getLongitude() - req.getLng());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(req.getLat())) * Math.cos(Math.toRadians(hostel.getLatitude()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
