package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.CarSearchRequest;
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
public class CarSearchService {
    private final CarRentalOperatorRepository operatorRepository;
    private final CarRepository carRepository;
    private final CarBookingRepository bookingRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final CarOperatorService operatorService;
    private final FeaturedListingService featuredListingService;
    private final CarMapper mapper;
    private final HotelMapper hotelMapper;
    private final RentalAvailability availability;

    public PageResponse<CarOperatorSummaryResponse> searchOperators(CarSearchRequest req) {
        List<CarRentalOperator> ops = operatorRepository.findByStatusAndDeletedFalse(PropertyStatus.APPROVED, Pageable.unpaged()).getContent();
        Map<UUID, Integer> featured = featuredListingService.activePriority(PlatformEntityType.CAR);
        List<CarOperatorSummaryResponse> results = new ArrayList<>();

        for (CarRentalOperator op : ops) {
            if (notBlank(req.getCity()) && !cityMatches(op, req.getCity())) continue;
            List<Car> fleet = visibleFleet(op.getId());
            if (fleet.isEmpty()) continue;
            if (req.getCategory() != null && fleet.stream().noneMatch(c -> c.getCategory() == req.getCategory())) continue;
            if (req.getFuelType() != null && fleet.stream().noneMatch(c -> c.getFuelType() == req.getFuelType())) continue;
            if (req.getTransmission() != null && fleet.stream().noneMatch(c -> c.getTransmission() == req.getTransmission())) continue;
            if (Boolean.TRUE.equals(req.getElectricOnly()) && fleet.stream().noneMatch(c -> c.getCategory() == CarCategory.ELECTRIC)) continue;
            if (req.getMinSeats() != null && fleet.stream().noneMatch(c -> c.getSeats() >= req.getMinSeats())) continue;

            int available = countAvailable(fleet, req.getPickupAt(), req.getReturnAt());
            if (req.getPickupAt() != null && req.getReturnAt() != null && available == 0) continue;

            BigDecimal starting = fleet.stream()
                    .map(c -> coalesce(c.getDailyRate(), op.getDailyRate()))
                    .filter(r -> r.signum() > 0)
                    .min(BigDecimal::compareTo)
                    .orElse(op.getDailyRate());
            if (req.getMaxPrice() != null && starting.compareTo(req.getMaxPrice()) > 0) continue;

            Set<CarCategory> categories = fleet.stream().map(Car::getCategory).collect(Collectors.toCollection(LinkedHashSet::new));
            Double avg = reviewRepository.averageRating(CarOperatorService.PROPERTY_TYPE, op.getId());
            long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(CarOperatorService.PROPERTY_TYPE, op.getId());

            results.add(CarOperatorSummaryResponse.builder()
                    .id(op.getId()).name(op.getName()).baseCity(op.getBaseCity())
                    .thumbnailUrl(thumbnail(op.getId())).featured(featured.containsKey(op.getId()))
                    .averageRating(avg).reviewCount(reviewCount)
                    .categories(new ArrayList<>(categories)).startingRate(starting).availableCars(available)
                    .build());
        }

        if ("PRICE_ASC".equalsIgnoreCase(req.getSort())) {
            results.sort(Comparator.comparing(CarOperatorSummaryResponse::getStartingRate, Comparator.nullsLast(BigDecimal::compareTo)));
        } else if ("RATING".equalsIgnoreCase(req.getSort())) {
            results.sort(Comparator.comparing(CarOperatorSummaryResponse::getAverageRating, Comparator.nullsLast(Comparator.reverseOrder())));
        } else {
            results.sort(Comparator.comparing((CarOperatorSummaryResponse o) -> featured.getOrDefault(o.getId(), 0)).reversed());
        }

        return paginate(results, req.getPage(), req.getSize());
    }

    public PageResponse<CarResponse> searchCars(CarSearchRequest req) {
        List<CarResponse> results = new ArrayList<>();
        List<CarRentalOperator> ops = operatorRepository.findByStatusAndDeletedFalse(PropertyStatus.APPROVED, Pageable.unpaged()).getContent();

        for (CarRentalOperator op : ops) {
            if (notBlank(req.getCity()) && !cityMatches(op, req.getCity())) continue;
            for (Car car : visibleFleet(op.getId())) {
                if (!matchesCar(car, req)) continue;
                if (!isAvailable(car, req.getPickupAt(), req.getReturnAt())) continue;
                var images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                        PropertyImageService.OWNER_CAR, car.getId());
                results.add(mapper.toCar(car, images));
            }
        }

        if ("PRICE_ASC".equalsIgnoreCase(req.getSort())) {
            results.sort(Comparator.comparing(CarResponse::getDailyRate, Comparator.nullsLast(BigDecimal::compareTo)));
        } else if ("PRICE_DESC".equalsIgnoreCase(req.getSort())) {
            results.sort(Comparator.comparing(CarResponse::getDailyRate, Comparator.nullsLast(Comparator.reverseOrder())));
        }

        return paginate(results, req.getPage(), req.getSize());
    }

    public CarOperatorDetailResponse operatorDetail(UUID operatorId) {
        CarRentalOperator op = operatorService.requireApproved(operatorId);
        CarOperatorResponse operator = operatorService.buildResponse(op);
        var fleet = visibleFleet(operatorId).stream()
                .map(c -> mapper.toCar(c, imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                        PropertyImageService.OWNER_CAR, c.getId())))
                .collect(Collectors.toList());
        return CarOperatorDetailResponse.builder().operator(operator).fleet(fleet).build();
    }

    public CarResponse carDetail(UUID carId) {
        Car car = carRepository.findById(carId).filter(c -> !c.isDeleted())
                .orElseThrow(() -> new com.explorenext.booking.exception.BookingException("Car not found",
                        org.springframework.http.HttpStatus.NOT_FOUND));
        operatorService.requireApproved(car.getOperator().getId());
        if (!car.isVisible() || car.getStatus() != CarFleetStatus.ACTIVE)
            throw new com.explorenext.booking.exception.BookingException("Car not available",
                    org.springframework.http.HttpStatus.BAD_REQUEST);
        var images = imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                PropertyImageService.OWNER_CAR, car.getId());
        return mapper.toCar(car, images);
    }

    private List<Car> visibleFleet(UUID operatorId) {
        return carRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(operatorId).stream()
                .filter(Car::isVisible)
                .filter(c -> c.getStatus() == CarFleetStatus.ACTIVE)
                .collect(Collectors.toList());
    }

    private boolean matchesCar(Car c, CarSearchRequest req) {
        if (req.getCategory() != null && c.getCategory() != req.getCategory()) return false;
        if (req.getFuelType() != null && c.getFuelType() != req.getFuelType()) return false;
        if (req.getTransmission() != null && c.getTransmission() != req.getTransmission()) return false;
        if (Boolean.TRUE.equals(req.getElectricOnly()) && c.getCategory() != CarCategory.ELECTRIC) return false;
        if (req.getMinSeats() != null && c.getSeats() < req.getMinSeats()) return false;
        BigDecimal rate = coalesce(c.getDailyRate(), c.getOperator().getDailyRate());
        if (req.getMaxPrice() != null && rate.compareTo(req.getMaxPrice()) > 0) return false;
        return true;
    }

    private boolean isAvailable(Car car, Instant pickup, Instant returnAt) {
        if (pickup == null || returnAt == null) return true;
        if (availability.isUnderMaintenance(pickup, returnAt, car.getMaintenanceUntil())) return false;
        List<CarBookingStatus> active = List.of(CarBookingStatus.REQUESTED, CarBookingStatus.CONFIRMED, CarBookingStatus.PICKED_UP);
        return bookingRepository.findConflicts(car.getId(), pickup, returnAt, active, null).isEmpty();
    }

    private int countAvailable(List<Car> fleet, Instant pickup, Instant returnAt) {
        if (pickup == null || returnAt == null) return fleet.size();
        return (int) fleet.stream().filter(c -> isAvailable(c, pickup, returnAt)).count();
    }

    private boolean cityMatches(CarRentalOperator op, String city) {
        if (op.getBaseCity() != null && op.getBaseCity().toLowerCase().contains(city.toLowerCase())) return true;
        return hotelMapper.csvToList(op.getOperatingCities()).stream()
                .anyMatch(l -> l.toLowerCase().contains(city.toLowerCase()));
    }

    private String thumbnail(UUID operatorId) {
        return imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                        PropertyImageService.OWNER_CAR_OPERATOR, operatorId).stream()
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
