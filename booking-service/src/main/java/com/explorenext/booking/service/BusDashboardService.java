package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.BusBookingStatus;
import com.explorenext.booking.enums.BusTripStatus;
import com.explorenext.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusDashboardService {
    private final BusOperatorRepository operatorRepository;
    private final BusTripRepository tripRepository;
    private final BusBookingRepository bookingRepository;
    private final PropertyReviewRepository reviewRepository;
    private final BusMapper mapper;
    private final HotelMapper hotelMapper;

    public BusDashboardResponse dashboard(Partner partner) {
        List<BusOperator> operators = operatorRepository.findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(partner.getId());
        List<BusBooking> bookings = bookingRepository.findByPartnerIdAndDeletedFalse(partner.getId());
        List<BusTrip> trips = tripRepository.findByPartnerIdAndDeletedFalseOrderByDepartureAtDesc(partner.getId());

        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal revenueToday = BigDecimal.ZERO;
        long completed = 0, cancelled = 0, tripsToday = 0;
        long bookedSeats = 0, totalSeats = 0;
        Map<String, PopularRouteResponse> routeStats = new HashMap<>();
        Map<YearMonth, BigDecimal> monthlyRevenue = new TreeMap<>();
        Map<YearMonth, Long> monthlyTrips = new TreeMap<>();
        List<BusTrip> upcoming = new ArrayList<>();

        Instant now = Instant.now();
        for (BusBooking b : bookings) {
            if (b.getStatus() == BusBookingStatus.COMPLETED) {
                completed++;
                revenue = revenue.add(b.getTotalAmount());
                LocalDate d = LocalDate.ofInstant(b.getCreatedAt(), zone);
                if (d.equals(today)) revenueToday = revenueToday.add(b.getTotalAmount());
                YearMonth ym = YearMonth.from(d);
                monthlyRevenue.merge(ym, b.getTotalAmount(), BigDecimal::add);
                monthlyTrips.merge(ym, 1L, Long::sum);
                String key = b.getTrip().getRoute().getOrigin() + "|" + b.getTrip().getRoute().getDestination();
                routeStats.compute(key, (k, v) -> {
                    if (v == null) return PopularRouteResponse.builder()
                            .origin(b.getTrip().getRoute().getOrigin())
                            .destination(b.getTrip().getRoute().getDestination())
                            .tripCount(1).revenue(b.getTotalAmount()).build();
                    return PopularRouteResponse.builder()
                            .origin(v.getOrigin()).destination(v.getDestination())
                            .tripCount(v.getTripCount() + 1)
                            .revenue(v.getRevenue().add(b.getTotalAmount())).build();
                });
            }
            if (b.getStatus() == BusBookingStatus.CANCELLED || b.getStatus() == BusBookingStatus.REFUNDED) cancelled++;
        }

        for (BusTrip t : trips) {
            if (LocalDate.ofInstant(t.getDepartureAt(), zone).equals(today)) tripsToday++;
            if (t.getDepartureAt().isAfter(now) && t.getStatus().bookable()) upcoming.add(t);
            totalSeats += t.getTotalSeats();
            bookedSeats += (t.getTotalSeats() - t.getAvailableSeats());
        }

        double occupancy = totalSeats == 0 ? 0 : (bookedSeats * 100.0 / totalSeats);
        long totalBookings = bookings.size();
        double cancelRate = totalBookings == 0 ? 0 : (cancelled * 100.0 / totalBookings);

        Double avgRating = null;
        long reviewCount = 0;
        List<PropertyReviewResponse> recentReviews = new ArrayList<>();
        for (BusOperator op : operators) {
            Double a = reviewRepository.averageRating(BusOperatorService.PROPERTY_TYPE, op.getId());
            if (a != null) avgRating = avgRating == null ? a : (avgRating + a) / 2;
            reviewCount += reviewRepository.countByPropertyTypeAndPropertyIdAndDeletedFalse(BusOperatorService.PROPERTY_TYPE, op.getId());
        }

        List<RevenueSeriesPoint> series = monthlyRevenue.entrySet().stream()
                .map(e -> RevenueSeriesPoint.builder()
                        .label(e.getKey().getMonth().name().substring(0, 3))
                        .revenue(e.getValue())
                        .trips(monthlyTrips.getOrDefault(e.getKey(), 0L))
                        .build())
                .collect(Collectors.toList());

        List<PopularRouteResponse> popular = routeStats.values().stream()
                .sorted(Comparator.comparing(PopularRouteResponse::getTripCount).reversed())
                .limit(5)
                .collect(Collectors.toList());

        upcoming.sort(Comparator.comparing(BusTrip::getDepartureAt));

        return BusDashboardResponse.builder()
                .revenue(revenue)
                .revenueToday(revenueToday)
                .tripsToday(tripsToday)
                .completedTrips(completed)
                .cancelledTrips(cancelled)
                .occupancyPercent(occupancy)
                .cancellationRate(cancelRate)
                .averageRating(avgRating)
                .reviewCount(reviewCount)
                .popularRoutes(popular)
                .upcomingTrips(upcoming.stream().limit(10).map(mapper::toTrip).collect(Collectors.toList()))
                .revenueSeries(series)
                .recentReviews(recentReviews)
                .build();
    }
}
