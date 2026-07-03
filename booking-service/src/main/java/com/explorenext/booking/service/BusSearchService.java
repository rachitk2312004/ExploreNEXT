package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.BusSearchRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.Bus;
import com.explorenext.booking.entity.BusOperator;
import com.explorenext.booking.entity.BusRoute;
import com.explorenext.booking.entity.BusTrip;
import com.explorenext.booking.entity.PropertyImage;
import com.explorenext.booking.enums.*;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.FeaturedListingService;
import com.explorenext.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusSearchService {
    private final BusOperatorRepository operatorRepository;
    private final BusTripRepository tripRepository;
    private final BusRepository busRepository;
    private final BusRouteRepository routeRepository;
    private final PropertyImageRepository imageRepository;
    private final PropertyReviewRepository reviewRepository;
    private final BusOperatorService operatorService;
    private final FeaturedListingService featuredListingService;
    private final BusMapper mapper;
    private final BusTripService tripService;
    private final HotelMapper hotelMapper;

    public PageResponse<BusTripResponse> searchTrips(BusSearchRequest req) {
        String origin = blank(req.getOrigin(), "");
        String destination = blank(req.getDestination(), "");
        LocalDate date = req.getTravelDate() != null ? req.getTravelDate() : LocalDate.now();
        ZoneId zone = ZoneId.systemDefault();
        Instant from = date.atStartOfDay(zone).toInstant();
        Instant to = date.plusDays(1).atStartOfDay(zone).toInstant();

        Pageable pageable = PageRequest.of(req.getPage(), Math.min(req.getSize(), 50), Sort.by("departureAt").ascending());
        Page<BusTrip> page = tripRepository.searchTrips(origin, destination, from, to,
                List.of(BusTripStatus.SCHEDULED, BusTripStatus.BOARDING), pageable);

        List<BusTripResponse> filtered = page.getContent().stream()
                .filter(t -> t.getOperator().getStatus() == PropertyStatus.APPROVED)
                .filter(t -> matchesFilters(t, req))
                .map(mapper::toTrip)
                .collect(Collectors.toList());

        return PageResponse.<BusTripResponse>builder()
                .content(filtered)
                .page(req.getPage())
                .size(req.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    public BusTripDetailResponse tripDetail(UUID tripId) {
        return tripService.getTripDetail(tripId);
    }

    public BusOperatorDetailResponse operatorDetail(UUID operatorId) {
        BusOperator op = operatorService.requireApproved(operatorId);
        BusOperatorResponse operator = operatorService.buildResponse(op);
        var routes = routeRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(operatorId).stream()
                .filter(BusRoute::isActive)
                .map(mapper::toRoute)
                .collect(Collectors.toList());
        var fleet = busRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(operatorId).stream()
                .filter(Bus::isVisible)
                .filter(b -> b.getStatus() == BusFleetStatus.ACTIVE)
                .map(b -> mapper.toBus(b, List.of(), Set.of()))
                .collect(Collectors.toList());
        return BusOperatorDetailResponse.builder().operator(operator).routes(routes).fleet(fleet).build();
    }

    public PageResponse<BusOperatorSummaryResponse> searchOperators(BusSearchRequest req) {
        List<BusOperator> ops = operatorRepository.findByStatusAndDeletedFalse(PropertyStatus.APPROVED, Pageable.unpaged()).getContent();
        Map<UUID, Integer> featured = featuredListingService.activePriority(PlatformEntityType.BUS);
        List<BusOperatorSummaryResponse> results = new ArrayList<>();
        for (BusOperator op : ops) {
            if (notBlank(req.getOrigin()) && !regionMatches(op, req.getOrigin())) continue;
            List<Bus> buses = busRepository.findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(op.getId());
            if (req.getBusType() != null && buses.stream().noneMatch(b -> b.getBusType() == req.getBusType())) continue;
            if (req.getAmenities() != null && !req.getAmenities().isEmpty()) {
                boolean ok = buses.stream().anyMatch(b -> hasAmenities(b, req.getAmenities()));
                if (!ok) continue;
            }
            Double avg = reviewRepository.averageRating(BusOperatorService.PROPERTY_TYPE, op.getId());
            long reviewCount = reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(BusOperatorService.PROPERTY_TYPE, op.getId());
            Set<BusType> types = buses.stream().map(Bus::getBusType).collect(Collectors.toSet());
            results.add(BusOperatorSummaryResponse.builder()
                    .id(op.getId())
                    .name(op.getName())
                    .baseRegion(op.getBaseRegion())
                    .thumbnailUrl(thumbnail(op.getId()))
                    .featured(featured.containsKey(op.getId()))
                    .averageRating(avg)
                    .reviewCount(reviewCount)
                    .busTypes(new ArrayList<>(types))
                    .startingFare(op.getBaseFare())
                    .upcomingTrips(0)
                    .build());
        }
        int total = results.size();
        int from = Math.min(req.getPage() * req.getSize(), total);
        int to = Math.min(from + req.getSize(), total);
        return PageResponse.<BusOperatorSummaryResponse>builder()
                .content(results.subList(from, to))
                .page(req.getPage())
                .size(req.getSize())
                .totalElements(total)
                .totalPages(req.getSize() == 0 ? 0 : (int) Math.ceil((double) total / req.getSize()))
                .last(to >= total)
                .build();
    }

    private boolean matchesFilters(BusTrip t, BusSearchRequest req) {
        if (req.getBusType() != null && t.getBus().getBusType() != req.getBusType()) return false;
        if (req.getMinSeats() > 0 && t.getAvailableSeats() < req.getMinSeats()) return false;
        if (req.getMaxPrice() != null && t.getBaseFare().compareTo(req.getMaxPrice()) > 0) return false;
        if (req.getAmenities() != null && !req.getAmenities().isEmpty() && !hasAmenities(t.getBus(), req.getAmenities())) return false;
        if (notBlank(req.getDepartureAfter())) {
            LocalTime after = LocalTime.parse(req.getDepartureAfter());
            LocalTime dep = t.getDepartureAt().atZone(ZoneId.systemDefault()).toLocalTime();
            if (dep.isBefore(after)) return false;
        }
        if (notBlank(req.getArrivalBefore())) {
            LocalTime before = LocalTime.parse(req.getArrivalBefore());
            LocalTime arr = t.getArrivalAt().atZone(ZoneId.systemDefault()).toLocalTime();
            if (arr.isAfter(before)) return false;
        }
        return true;
    }

    private boolean hasAmenities(Bus bus, List<String> required) {
        Set<String> have = new HashSet<>(hotelMapper.csvToList(bus.getAmenities()));
        return required.stream().map(String::toLowerCase).allMatch(r -> have.stream().map(String::toLowerCase).anyMatch(h -> h.contains(r)));
    }

    private boolean regionMatches(BusOperator op, String q) {
        if (op.getBaseRegion().toLowerCase().contains(q.toLowerCase())) return true;
        return hotelMapper.csvToList(op.getOperatingRegions()).stream()
                .anyMatch(r -> r.toLowerCase().contains(q.toLowerCase()));
    }

    private String thumbnail(UUID operatorId) {
        return imageRepository.findByOwnerTypeAndOwnerIdAndDeletedFalseOrderBySortOrderAsc(
                        PropertyImageService.OWNER_BUS_OPERATOR, operatorId).stream()
                .filter(PropertyImage::isThumbnail)
                .map(PropertyImage::getUrl)
                .findFirst()
                .orElse(null);
    }

    private String blank(String s, String fallback) {
        return s == null || s.isBlank() ? fallback : s;
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
