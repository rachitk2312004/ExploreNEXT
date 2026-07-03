package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.BikeSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.*;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.FeaturedListingService;
import com.explorenext.booking.repository.*;
import com.explorenext.booking.transport.rental.RentalAvailability;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BikeSearchService {
    private final BikeRentalOperatorRepository operatorRepository;
    private final BikeRepository bikeRepository;
    private final BikeBookingRepository bookingRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final BikeOperatorService operatorService;
    private final FeaturedListingService featuredListingService;
    private final BikeMapper mapper;
    private final HotelMapper hotelMapper;
    private final RentalAvailability availability;

    public PageResponse<BikeOperatorSummaryResponse> searchOperators(BikeSearchRequest req) {
        List<BikeRentalOperator> ops = operatorRepository.findByStatusAndDeletedFalse(PropertyStatus.APPROVED, Pageable.unpaged()).getContent();
        Map<UUID, Integer> featured = featuredListingService.activePriority(PlatformEntityType.BIKE);
        List<BikeOperatorSummaryResponse> results = new ArrayList<>();

        for (BikeRentalOperator op : ops) {
            if (notBlank(req.getCity()) && !cityMatches(op, req.getCity())) continue;
            List<Bike> fleet = visibleFleet(op.getId());
            if (fleet.isEmpty()) continue;
            if (req.getCategory() != null && fleet.stream().noneMatch(b -> b.getCategory() == req.getCategory())) continue;
            if (req.getFuelType() != null && fleet.stream().noneMatch(b -> b.getFuelType() == req.getFuelType())) continue;
            if (Boolean.TRUE.equals(req.getElectricOnly()) && fleet.stream().noneMatch(b -> b.getCategory() == BikeCategory.ELECTRIC)) continue;
            if (Boolean.TRUE.equals(req.getHelmetIncluded()) && fleet.stream().noneMatch(Bike::isHelmetIncluded)) continue;

            int available = countAvailable(fleet, req.getPickupAt(), req.getReturnAt());
            if (req.getPickupAt() != null && req.getReturnAt() != null && available == 0) continue;

            BigDecimal starting = fleet.stream()
                    .map(b -> coalesce(b.getFullDayRate(), op.getFullDayRate()))
                    .filter(r -> r.signum() > 0)
                    .min(BigDecimal::compareTo)
                    .orElse(op.getFullDayRate());
            if (req.getMaxPrice() != null && starting.compareTo(req.getMaxPrice()) > 0) continue;

            Set<BikeCategory> categories = fleet.stream().map(Bike::getCategory).collect(Collectors.toCollection(LinkedHashSet::new));
            Double avg = reviewRepository.averageRating(BikeOperatorService.PROPERTY_TYPE, op.getId());
            long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(BikeOperatorService.PROPERTY_TYPE, op.getId());

            results.add(BikeOperatorSummaryResponse.builder()
                    .id(op.getId()).name(op.getName()).baseCity(op.getBaseCity())
                    .thumbnailUrl(thumbnail(op.getId())).featured(featured.containsKey(op.getId()))
                    .averageRating(avg).reviewCount(reviewCount)
                    .categories(new ArrayList<>(categories)).startingRate(starting).availableBikes(available)
                    .build());
        }

        if ("PRICE_ASC".equalsIgnoreCase(req.getSort())) {
            results.sort(Comparator.comparing(BikeOperatorSummaryResponse::getStartingRate, Comparator.nullsLast(BigDecimal::compareTo)));
        } else if ("RATING".equalsIgnoreCase(req.getSort())) {
            results.sort(Comparator.comparing(BikeOperatorSummaryResponse::getAverageRating, Comparator.nullsLast(Comparator.reverseOrder())));
        } else {
            results.sort(Comparator.comparing((BikeOperatorSummaryResponse o) -> featured.getOrDefault(o.getId(), 0)).reversed());
        }

        return paginate(results, req.getPage(), req.getSize());
    }

    public PageResponse<BikeResponse> searchBikes(BikeSearchRequest req) {
        List<BikeResponse> results = new ArrayList<>();
        List<BikeRentalOperator> ops = operatorRepository.findByStatusAndDeletedFalse(PropertyStatus.APPROVED, Pageable.unpaged()).getContent();

        for (BikeRentalOperator op : ops) {
            if (notBlank(req.getCity()) && !cityMatches(op, req.getCity())) continue;
            for (Bike bike : visibleFleet(op.getId())) {
                if (!matchesBike(bike, req)) continue;
                if (!isAvailable(bike, req.getPickupAt(), req.getReturnAt())) continue;
                var images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                        PropertyImageService.OWNER_BIKE, bike.getId());
                results.add(mapper.toBike(bike, images));
            }
        }

        if ("PRICE_ASC".equalsIgnoreCase(req.getSort())) {
            results.sort(Comparator.comparing(BikeResponse::getFullDayRate, Comparator.nullsLast(BigDecimal::compareTo)));
        } else if ("PRICE_DESC".equalsIgnoreCase(req.getSort())) {
            results.sort(Comparator.comparing(BikeResponse::getFullDayRate, Comparator.nullsLast(Comparator.reverseOrder())));
        }

        return paginate(results, req.getPage(), req.getSize());
    }

    public BikeOperatorDetailResponse operatorDetail(UUID operatorId) {
        BikeRentalOperator op = operatorService.requireApproved(operatorId);
        BikeOperatorResponse operator = operatorService.buildResponse(op);
        var fleet = visibleFleet(operatorId).stream()
                .map(b -> mapper.toBike(b, imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                        PropertyImageService.OWNER_BIKE, b.getId())))
                .collect(Collectors.toList());
        return BikeOperatorDetailResponse.builder().operator(operator).fleet(fleet).build();
    }

    public BikeResponse bikeDetail(UUID bikeId) {
        Bike bike = bikeRepository.findById(bikeId).filter(b -> !b.isDeleted())
                .orElseThrow(() -> new com.explorenext.booking.exception.BookingException("Bike not found",
                        org.springframework.http.HttpStatus.NOT_FOUND));
        operatorService.requireApproved(bike.getOperator().getId());
        if (!bike.isVisible() || bike.getStatus() != BikeFleetStatus.ACTIVE)
            throw new com.explorenext.booking.exception.BookingException("Bike not available",
                    org.springframework.http.HttpStatus.BAD_REQUEST);
        var images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_BIKE, bike.getId());
        return mapper.toBike(bike, images);
    }

    private List<Bike> visibleFleet(UUID operatorId) {
        return bikeRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(operatorId).stream()
                .filter(Bike::isVisible)
                .filter(b -> b.getStatus() == BikeFleetStatus.ACTIVE)
                .collect(Collectors.toList());
    }

    private boolean matchesBike(Bike b, BikeSearchRequest req) {
        if (req.getCategory() != null && b.getCategory() != req.getCategory()) return false;
        if (req.getFuelType() != null && b.getFuelType() != req.getFuelType()) return false;
        if (Boolean.TRUE.equals(req.getElectricOnly()) && b.getCategory() != BikeCategory.ELECTRIC) return false;
        if (Boolean.TRUE.equals(req.getHelmetIncluded()) && !b.isHelmetIncluded()) return false;
        BigDecimal rate = coalesce(b.getFullDayRate(), b.getOperator().getFullDayRate());
        if (req.getMaxPrice() != null && rate.compareTo(req.getMaxPrice()) > 0) return false;
        return true;
    }

    private boolean isAvailable(Bike bike, Instant pickup, Instant returnAt) {
        if (pickup == null || returnAt == null) return true;
        if (availability.isUnderMaintenance(pickup, returnAt, bike.getMaintenanceUntil())) return false;
        List<BikeBookingStatus> active = List.of(BikeBookingStatus.REQUESTED, BikeBookingStatus.CONFIRMED, BikeBookingStatus.PICKED_UP);
        return bookingRepository.findConflicts(bike.getId(), pickup, returnAt, active, null).isEmpty();
    }

    private int countAvailable(List<Bike> fleet, Instant pickup, Instant returnAt) {
        if (pickup == null || returnAt == null) return fleet.size();
        return (int) fleet.stream().filter(b -> isAvailable(b, pickup, returnAt)).count();
    }

    private boolean cityMatches(BikeRentalOperator op, String city) {
        if (op.getBaseCity() != null && op.getBaseCity().toLowerCase().contains(city.toLowerCase())) return true;
        return hotelMapper.csvToList(op.getOperatingLocations()).stream()
                .anyMatch(l -> l.toLowerCase().contains(city.toLowerCase()));
    }

    private String thumbnail(UUID operatorId) {
        return imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                        PropertyImageService.OWNER_BIKE_OPERATOR, operatorId).stream()
                .filter(PropertyImage::isThumbnail)
                .map(PropertyImage::getUrl)
                .findFirst()
                .orElse(null);
    }

    private BigDecimal coalesce(BigDecimal a, BigDecimal b) {
        return a != null && a.signum() > 0 ? a : (b == null ? BigDecimal.ZERO : b);
    }

    private <T> PageResponse<T> paginate(List<T> items, int page, int size) {
        int s = Math.min(Math.max(size, 1), 50);
        int from = Math.min(page * s, items.size());
        int to = Math.min(from + s, items.size());
        return PageResponse.<T>builder()
                .content(items.subList(from, to))
                .page(page).size(s).totalElements(items.size())
                .totalPages(s == 0 ? 0 : (int) Math.ceil((double) items.size() / s))
                .last(to >= items.size())
                .build();
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
