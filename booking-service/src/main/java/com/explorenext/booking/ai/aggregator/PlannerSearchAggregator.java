package com.explorenext.booking.ai.aggregator;

import com.explorenext.booking.ai.dto.*;
import com.explorenext.booking.ai.ranking.ListingScoreService;
import com.explorenext.booking.dto.request.*;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.finance.coupon.FinanceCouponService;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.service.FeaturedListingService;
import com.explorenext.booking.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlannerSearchAggregator {

    private static final Set<PlatformEntityType> ACCOMMODATION_TYPES = EnumSet.of(
            PlatformEntityType.HOTEL, PlatformEntityType.HOSTEL, PlatformEntityType.HOUSE);
    private static final Set<PlatformEntityType> TRANSPORT_TYPES = EnumSet.of(
            PlatformEntityType.TAXI, PlatformEntityType.BUS, PlatformEntityType.BIKE, PlatformEntityType.CAR);
    private static final Set<PlatformEntityType> ALL_TYPES;

    static {
        EnumSet<PlatformEntityType> all = EnumSet.copyOf(ACCOMMODATION_TYPES);
        all.addAll(TRANSPORT_TYPES);
        ALL_TYPES = Collections.unmodifiableSet(all);
    }

    private final HotelSearchService hotelSearchService;
    private final HostelSearchService hostelSearchService;
    private final HouseSearchService houseSearchService;
    private final TaxiSearchService taxiSearchService;
    private final BusSearchService busSearchService;
    private final BikeSearchService bikeSearchService;
    private final CarSearchService carSearchService;
    private final FeaturedListingService featuredListingService;
    private final ListingScoreService listingScoreService;
    private final FinanceCouponService financeCouponService;

    public PlannerSearchResponse aggregate(PlannerSearchRequest req) {
        int limit = req.getLimitPerVertical() > 0 ? req.getLimitPerVertical() : 5;
        Set<PlatformEntityType> verticals = resolveVerticals(req);
        BigDecimal maxBudget = req.getMaxBudget();

        List<PlannerListingCard> accommodations = new ArrayList<>();
        List<PlannerListingCard> transport = new ArrayList<>();

        if (verticals.contains(PlatformEntityType.HOTEL)) {
            accommodations.addAll(rankAndLimit(searchHotels(req), maxBudget, limit));
        }
        if (verticals.contains(PlatformEntityType.HOSTEL)) {
            accommodations.addAll(rankAndLimit(searchHostels(req), maxBudget, limit));
        }
        if (verticals.contains(PlatformEntityType.HOUSE)) {
            accommodations.addAll(rankAndLimit(searchHouses(req), maxBudget, limit));
        }
        if (verticals.contains(PlatformEntityType.TAXI)) {
            transport.addAll(rankAndLimit(searchTaxis(req), maxBudget, limit));
        }
        if (verticals.contains(PlatformEntityType.BUS)) {
            transport.addAll(rankAndLimit(searchBuses(req), maxBudget, limit));
        }
        if (verticals.contains(PlatformEntityType.BIKE)) {
            transport.addAll(rankAndLimit(searchBikes(req), maxBudget, limit));
        }
        if (verticals.contains(PlatformEntityType.CAR)) {
            transport.addAll(rankAndLimit(searchCars(req), maxBudget, limit));
        }

        accommodations.sort(Comparator.comparing(PlannerListingCard::getScore, Comparator.nullsLast(Comparator.reverseOrder())));
        transport.sort(Comparator.comparing(PlannerListingCard::getScore, Comparator.nullsLast(Comparator.reverseOrder())));

        PlannerSuggestedCoupon suggestedCoupon = financeCouponService
                .suggestBestPlatformCoupon(estimateSubtotal(accommodations, transport))
                .map(d -> PlannerSuggestedCoupon.builder().code(d.code()).discount(d.discount()).build())
                .orElse(null);

        return PlannerSearchResponse.builder()
                .accommodations(accommodations)
                .transport(transport)
                .suggestedCoupon(suggestedCoupon)
                .build();
    }

    private Set<PlatformEntityType> resolveVerticals(PlannerSearchRequest req) {
        if (req.getIncludeVerticals() == null || req.getIncludeVerticals().isEmpty()) {
            return ALL_TYPES;
        }
        return req.getIncludeVerticals().stream()
                .filter(ALL_TYPES::contains)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(PlatformEntityType.class)));
    }

    private List<PlannerListingCard> searchHotels(PlannerSearchRequest req) {
        HotelSearchRequest search = HotelSearchRequest.builder()
                .city(req.getCity())
                .checkIn(req.getCheckIn())
                .checkOut(req.getCheckOut())
                .guests(req.getGuests())
                .maxPrice(req.getMaxBudget())
                .page(0)
                .size(50)
                .build();
        Map<UUID, Integer> featured = featuredListingService.activePriority(PlatformEntityType.HOTEL);
        return hotelSearchService.search(search).getContent().stream()
                .map(h -> PlannerListingCard.builder()
                        .entityType(PlatformEntityType.HOTEL)
                        .entityId(h.getId())
                        .name(h.getName())
                        .subtitle(starSubtitle(h.getStarRating()))
                        .city(h.getCity())
                        .rating(h.getAverageRating())
                        .reviewCount(h.getReviewCount())
                        .priceFrom(h.getStartingPrice())
                        .currency(h.getCurrency())
                        .featured(h.isFeatured())
                        .available(true)
                        .coverImageUrl(h.getThumbnailUrl())
                        .detailPath("/hotels/" + h.getId())
                        .build())
                .peek(c -> c.setFeatured(featured.containsKey(c.getEntityId()) || c.isFeatured()))
                .collect(Collectors.toList());
    }

    private List<PlannerListingCard> searchHostels(PlannerSearchRequest req) {
        HostelSearchRequest search = HostelSearchRequest.builder()
                .city(req.getCity())
                .checkIn(req.getCheckIn())
                .checkOut(req.getCheckOut())
                .guests(req.getGuests())
                .maxPrice(req.getMaxBudget())
                .page(0)
                .size(50)
                .build();
        Map<UUID, Integer> featured = featuredListingService.activePriority(PlatformEntityType.HOSTEL);
        return hostelSearchService.search(search).getContent().stream()
                .map(h -> PlannerListingCard.builder()
                        .entityType(PlatformEntityType.HOSTEL)
                        .entityId(h.getId())
                        .name(h.getName())
                        .subtitle(hostelSubtitle(h))
                        .city(h.getCity())
                        .rating(h.getAverageRating())
                        .reviewCount(h.getReviewCount())
                        .priceFrom(h.getStartingPrice())
                        .currency(h.getCurrency())
                        .featured(h.isFeatured())
                        .available(true)
                        .coverImageUrl(h.getThumbnailUrl())
                        .detailPath("/hostels/" + h.getId())
                        .build())
                .peek(c -> c.setFeatured(featured.containsKey(c.getEntityId()) || c.isFeatured()))
                .collect(Collectors.toList());
    }

    private List<PlannerListingCard> searchHouses(PlannerSearchRequest req) {
        HouseSearchRequest search = HouseSearchRequest.builder()
                .city(req.getCity())
                .checkIn(req.getCheckIn())
                .checkOut(req.getCheckOut())
                .guests(req.getGuests())
                .maxPrice(req.getMaxBudget())
                .page(0)
                .size(50)
                .build();
        Map<UUID, Integer> featured = featuredListingService.activePriority(PlatformEntityType.HOUSE);
        return houseSearchService.search(search).getContent().stream()
                .map(h -> PlannerListingCard.builder()
                        .entityType(PlatformEntityType.HOUSE)
                        .entityId(h.getId())
                        .name(h.getName())
                        .subtitle(h.getHouseType() != null ? h.getHouseType().name() : null)
                        .city(h.getCity())
                        .rating(h.getAverageRating())
                        .reviewCount(h.getReviewCount())
                        .priceFrom(h.getStartingPrice())
                        .currency(h.getCurrency())
                        .featured(h.isFeatured())
                        .available(true)
                        .coverImageUrl(h.getThumbnailUrl())
                        .detailPath("/houses/" + h.getId())
                        .build())
                .peek(c -> c.setFeatured(featured.containsKey(c.getEntityId()) || c.isFeatured()))
                .collect(Collectors.toList());
    }

    private List<PlannerListingCard> searchTaxis(PlannerSearchRequest req) {
        TaxiSearchRequest search = TaxiSearchRequest.builder()
                .city(req.getCity())
                .availableOnly(true)
                .page(0)
                .size(50)
                .build();
        Map<UUID, Integer> featured = featuredListingService.activePriority(PlatformEntityType.TAXI);
        return taxiSearchService.search(search).getContent().stream()
                .map(t -> PlannerListingCard.builder()
                        .entityType(PlatformEntityType.TAXI)
                        .entityId(t.getId())
                        .name(t.getName())
                        .subtitle(t.getBaseCity())
                        .city(t.getBaseCity())
                        .rating(t.getAverageRating())
                        .reviewCount(t.getReviewCount())
                        .priceFrom(t.getStartingPerKmRate())
                        .currency(t.getCurrency())
                        .featured(t.isFeatured())
                        .available(t.getAvailableDrivers() > 0)
                        .coverImageUrl(t.getThumbnailUrl())
                        .detailPath("/taxis/" + t.getId())
                        .build())
                .peek(c -> c.setFeatured(featured.containsKey(c.getEntityId()) || c.isFeatured()))
                .collect(Collectors.toList());
    }

    private List<PlannerListingCard> searchBuses(PlannerSearchRequest req) {
        BusSearchRequest search = BusSearchRequest.builder()
                .origin(req.getOrigin())
                .destination(req.getDestination())
                .travelDate(req.getTravelDate())
                .maxPrice(req.getMaxBudget())
                .page(0)
                .size(50)
                .build();
        Map<UUID, Integer> featured = featuredListingService.activePriority(PlatformEntityType.BUS);
        return busSearchService.searchTrips(search).getContent().stream()
                .map(t -> PlannerListingCard.builder()
                        .entityType(PlatformEntityType.BUS)
                        .entityId(t.getId())
                        .name(t.getRouteName() != null ? t.getRouteName() : t.getOperatorName())
                        .subtitle(routeSubtitle(t.getOrigin(), t.getDestination()))
                        .city(t.getOrigin())
                        .rating(null)
                        .reviewCount(0L)
                        .priceFrom(t.getBaseFare())
                        .currency("INR")
                        .featured(t.getOperatorId() != null && featured.containsKey(t.getOperatorId()))
                        .available(t.getAvailableSeats() > 0)
                        .coverImageUrl(null)
                        .detailPath("/buses/trips/" + t.getId())
                        .build())
                .collect(Collectors.toList());
    }

    private List<PlannerListingCard> searchBikes(PlannerSearchRequest req) {
        BikeSearchRequest search = BikeSearchRequest.builder()
                .city(req.getCity())
                .pickupAt(req.getPickupAt())
                .returnAt(req.getReturnAt())
                .maxPrice(req.getMaxBudget())
                .page(0)
                .size(50)
                .build();
        Map<UUID, Integer> featured = featuredListingService.activePriority(PlatformEntityType.BIKE);
        return bikeSearchService.searchOperators(search).getContent().stream()
                .map(b -> PlannerListingCard.builder()
                        .entityType(PlatformEntityType.BIKE)
                        .entityId(b.getId())
                        .name(b.getName())
                        .subtitle(b.getBaseCity())
                        .city(b.getBaseCity())
                        .rating(b.getAverageRating())
                        .reviewCount(b.getReviewCount())
                        .priceFrom(b.getStartingRate())
                        .currency("INR")
                        .featured(b.isFeatured())
                        .available(b.getAvailableBikes() > 0)
                        .coverImageUrl(b.getThumbnailUrl())
                        .detailPath("/bikes/operators/" + b.getId())
                        .build())
                .peek(c -> c.setFeatured(featured.containsKey(c.getEntityId()) || c.isFeatured()))
                .collect(Collectors.toList());
    }

    private List<PlannerListingCard> searchCars(PlannerSearchRequest req) {
        CarSearchRequest search = CarSearchRequest.builder()
                .city(req.getCity())
                .pickupAt(req.getPickupAt())
                .returnAt(req.getReturnAt())
                .maxPrice(req.getMaxBudget())
                .page(0)
                .size(50)
                .build();
        Map<UUID, Integer> featured = featuredListingService.activePriority(PlatformEntityType.CAR);
        return carSearchService.searchOperators(search).getContent().stream()
                .map(c -> PlannerListingCard.builder()
                        .entityType(PlatformEntityType.CAR)
                        .entityId(c.getId())
                        .name(c.getName())
                        .subtitle(c.getBaseCity())
                        .city(c.getBaseCity())
                        .rating(c.getAverageRating())
                        .reviewCount(c.getReviewCount())
                        .priceFrom(c.getStartingRate())
                        .currency("INR")
                        .featured(c.isFeatured())
                        .available(c.getAvailableCars() > 0)
                        .coverImageUrl(c.getThumbnailUrl())
                        .detailPath("/cars/operators/" + c.getId())
                        .build())
                .peek(card -> card.setFeatured(featured.containsKey(card.getEntityId()) || card.isFeatured()))
                .collect(Collectors.toList());
    }

    private List<PlannerListingCard> rankAndLimit(
            List<PlannerListingCard> cards,
            BigDecimal maxBudget,
            int limit) {
        for (PlannerListingCard card : cards) {
            card.setScore(listingScoreService.score(card, maxBudget));
        }
        return cards.stream()
                .sorted(Comparator.comparing(PlannerListingCard::getScore, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .collect(Collectors.toList());
    }

    private BigDecimal estimateSubtotal(List<PlannerListingCard> accommodations, List<PlannerListingCard> transport) {
        BigDecimal subtotal = BigDecimal.ZERO;
        subtotal = subtotal.add(minPrice(accommodations));
        subtotal = subtotal.add(minPrice(transport));
        return subtotal;
    }

    private BigDecimal minPrice(List<PlannerListingCard> cards) {
        return cards.stream()
                .map(PlannerListingCard::getPriceFrom)
                .filter(Objects::nonNull)
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
    }

    private String starSubtitle(Integer stars) {
        return stars == null ? null : stars + "-star";
    }

    private String hostelSubtitle(HostelSummaryResponse h) {
        if (h.isHasDorms() && h.isHasPrivateRooms()) {
            return "Dorms & private rooms";
        }
        if (h.isHasDorms()) {
            return "Dorms";
        }
        if (h.isHasPrivateRooms()) {
            return "Private rooms";
        }
        return null;
    }

    private String routeSubtitle(String origin, String destination) {
        if (origin == null && destination == null) {
            return null;
        }
        if (origin == null) {
            return destination;
        }
        if (destination == null) {
            return origin;
        }
        return origin + " → " + destination;
    }
}
