package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.TaxiSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.entity.TaxiOperator;
import com.explorenext.booking.entity.Vehicle;
import com.explorenext.booking.enums.PropertyStatus;
import com.explorenext.booking.enums.VehicleStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.FeaturedListingService;
import com.explorenext.booking.repository.DriverRepository;
import com.explorenext.booking.repository.PropertyImageRepository;
import com.explorenext.booking.repository.PropertyReviewRepository;
import com.explorenext.booking.repository.TaxiOperatorRepository;
import com.explorenext.booking.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/** Guest-facing taxi operator search (filters + sort + pagination) and operator detail page. */
@Service
@RequiredArgsConstructor
public class TaxiSearchService {
    private final TaxiOperatorRepository operatorRepository;
    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final TaxiOperatorService operatorService;
    private final FeaturedListingService featuredListingService;
    private final TaxiMapper mapper;
    private final HotelMapper hotelMapper;

    public PageResponse<TaxiOperatorSummaryResponse> search(TaxiSearchRequest req) {
        List<TaxiOperator> candidates = operatorRepository
                .findByStatusAndDeletedFalse(PropertyStatus.APPROVED, Pageable.unpaged()).getContent();
        Map<UUID, Integer> featuredPriority = featuredListingService.activePriority(PlatformEntityType.TAXI);

        List<TaxiOperatorSummaryResponse> results = new ArrayList<>();
        for (TaxiOperator op : candidates) {
            if (notBlank(req.getCountry()) && !req.getCountry().equalsIgnoreCase(op.getCountry())) {
                continue;
            }
            if (notBlank(req.getCity()) && !servesCity(op, req.getCity())) {
                continue;
            }
            List<Vehicle> bookable = vehicleRepository
                    .findByOperator_IdAndDeletedFalseAndStatusAndVisibleTrue(op.getId(), VehicleStatus.ACTIVE);
            if (bookable.isEmpty()) {
                continue;
            }
            if (req.getCategory() != null
                    && bookable.stream().noneMatch(v -> v.getCategory() == req.getCategory())) {
                continue;
            }
            int maxSeats = bookable.stream().mapToInt(Vehicle::getSeats).max().orElse(0);
            if (req.getMinSeats() != null && maxSeats < req.getMinSeats()) {
                continue;
            }
            long availableDrivers = driverRepository
                    .countByOperator_IdAndDeletedFalseAndAvailableTrueAndActiveTrue(op.getId());
            if (Boolean.TRUE.equals(req.getAvailableOnly()) && availableDrivers == 0) {
                continue;
            }
            Double avg = reviewRepository.averageRating(TaxiOperatorService.PROPERTY_TYPE, op.getId());
            if (req.getMinRating() != null && (avg == null || avg < req.getMinRating())) {
                continue;
            }
            long reviewCount = reviewRepository
                    .countByPropertyTypeAndPropertyIdAndDeletedFalse(TaxiOperatorService.PROPERTY_TYPE, op.getId());
            BigDecimal startingRate = bookable.stream().map(Vehicle::getPerKmRate)
                    .filter(Objects::nonNull).min(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
            List<com.explorenext.booking.enums.VehicleCategory> categories = bookable.stream()
                    .map(Vehicle::getCategory).distinct().collect(Collectors.toList());

            results.add(TaxiOperatorSummaryResponse.builder()
                    .id(op.getId())
                    .name(op.getName())
                    .baseCity(op.getBaseCity())
                    .country(op.getCountry())
                    .operatingCities(hotelMapper.csvToList(op.getOperatingCities()))
                    .categories(categories)
                    .maxSeats(maxSeats)
                    .startingPerKmRate(startingRate)
                    .currency(op.getCurrency())
                    .thumbnailUrl(thumbnail(op))
                    .averageRating(avg)
                    .reviewCount(reviewCount)
                    .availableDrivers(availableDrivers)
                    .featured(featuredPriority.containsKey(op.getId()))
                    .status(op.getStatus())
                    .distanceKm(distanceKm(req, op))
                    .createdAt(op.getCreatedAt())
                    .build());
        }

        sort(results, req.getSort(), featuredPriority);

        int total = results.size();
        int from = Math.min(req.getPage() * req.getSize(), total);
        int to = Math.min(from + req.getSize(), total);
        List<TaxiOperatorSummaryResponse> pageContent = results.subList(from, to);
        int totalPages = req.getSize() == 0 ? 0 : (int) Math.ceil((double) total / req.getSize());
        return PageResponse.<TaxiOperatorSummaryResponse>builder()
                .content(pageContent)
                .page(req.getPage())
                .size(req.getSize())
                .totalElements(total)
                .totalPages(totalPages)
                .last(to >= total)
                .build();
    }

    public TaxiOperatorDetailResponse detail(UUID operatorId) {
        TaxiOperator op = operatorRepository.findByIdAndDeletedFalse(operatorId)
                .orElseThrow(() -> new BookingException("Operator not found", HttpStatus.NOT_FOUND));
        if (op.getStatus() != PropertyStatus.APPROVED) {
            throw new BookingException("Operator is not available", HttpStatus.NOT_FOUND);
        }
        TaxiOperatorResponse full = operatorService.buildResponse(op);
        List<VehicleResponse> vehicles = vehicleRepository
                .findByOperator_IdAndDeletedFalseAndStatusAndVisibleTrue(op.getId(), VehicleStatus.ACTIVE)
                .stream().map(this::vehicleResponse).collect(Collectors.toList());
        List<PropertyReviewResponse> recent = reviewRepository.findByPropertyTypeAndPropertyIdAndDeletedFalse(
                        TaxiOperatorService.PROPERTY_TYPE, operatorId,
                        PageRequest.of(0, 10, Sort.by("createdAt").descending()))
                .map(hotelMapper::toReview).getContent();
        return TaxiOperatorDetailResponse.builder()
                .operator(full)
                .vehicles(vehicles)
                .averageRating(full.getAverageRating())
                .reviewCount(full.getReviewCount())
                .recentReviews(recent)
                .build();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean servesCity(TaxiOperator op, String city) {
        if (op.getBaseCity() != null && op.getBaseCity().equalsIgnoreCase(city)) {
            return true;
        }
        for (String c : hotelMapper.csvToList(op.getOperatingCities())) {
            if (c.equalsIgnoreCase(city)) {
                return true;
            }
        }
        return false;
    }

    private VehicleResponse vehicleResponse(Vehicle v) {
        List<PropertyImage> images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_TAXI_VEHICLE, v.getId());
        return mapper.toVehicle(v, images);
    }

    private void sort(List<TaxiOperatorSummaryResponse> list, String sort, Map<UUID, Integer> featuredPriority) {
        String s = sort == null ? "FEATURED" : sort.toUpperCase();
        Comparator<TaxiOperatorSummaryResponse> cmp = switch (s) {
            case "PRICE_ASC" -> Comparator.comparing(TaxiOperatorSummaryResponse::getStartingPerKmRate,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case "PRICE_DESC" -> Comparator.comparing(TaxiOperatorSummaryResponse::getStartingPerKmRate,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case "RATING" -> Comparator.comparing(o -> o.getAverageRating() == null ? 0d : o.getAverageRating(),
                    Comparator.reverseOrder());
            case "DISTANCE" -> Comparator.comparing(o -> o.getDistanceKm() == null ? Double.MAX_VALUE : o.getDistanceKm());
            case "NEWEST" -> Comparator.comparing(TaxiOperatorSummaryResponse::getCreatedAt,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            default -> Comparator.comparingLong(TaxiOperatorSummaryResponse::getReviewCount).reversed();
        };
        Comparator<TaxiOperatorSummaryResponse> byFeatured = Comparator.comparingInt(
                (TaxiOperatorSummaryResponse o) -> featuredPriority.getOrDefault(o.getId(), Integer.MIN_VALUE)).reversed();
        list.sort(byFeatured.thenComparing(cmp));
    }

    private String thumbnail(TaxiOperator op) {
        List<PropertyImage> images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_TAXI_OPERATOR, op.getId());
        return images.stream().filter(PropertyImage::isThumbnail).map(PropertyImage::getUrl).findFirst()
                .orElseGet(() -> images.isEmpty() ? op.getCoverImageUrl() : images.get(0).getUrl());
    }

    private Double distanceKm(TaxiSearchRequest req, TaxiOperator op) {
        if (req.getLat() == null || req.getLng() == null || op.getLatitude() == null || op.getLongitude() == null) {
            return null;
        }
        double r = 6371.0;
        double dLat = Math.toRadians(op.getLatitude() - req.getLat());
        double dLng = Math.toRadians(op.getLongitude() - req.getLng());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(req.getLat())) * Math.cos(Math.toRadians(op.getLatitude()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
