package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.AnalyticsPeriodRequest;
import com.explorenext.booking.dto.response.*;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.BookingStatus;
import com.explorenext.booking.repository.BookingItemRepository;
import com.explorenext.booking.repository.BookingRepository;
import com.explorenext.booking.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PartnerAnalyticsService {
    private final AnalyticsService analyticsService;
    private final BookingRepository bookingRepository;
    private final BookingItemRepository bookingItemRepository;
    private final InventoryRepository inventoryRepository;

    @Transactional(readOnly = true)
    public PartnerAnalyticsResponse getAnalytics(Partner partner, Instant from, Instant to) {
        UUID partnerId = partner.getId();
        AnalyticsPeriodRequest req = new AnalyticsPeriodRequest();
        req.setFrom(from);
        req.setTo(to);
        AnalyticsResponse base = analyticsService.getAnalytics(req, partnerId);

        Instant now = Instant.now();
        ZonedDateTime zNow = ZonedDateTime.ofInstant(now, ZoneOffset.UTC);
        Instant currentMonthStart = zNow.withDayOfMonth(1).toInstant();
        Instant previousMonthStart = zNow.minusMonths(1).withDayOfMonth(1).toInstant();
        Instant previousMonthEnd = currentMonthStart.minus(1, ChronoUnit.SECONDS);

        BigDecimal currentMonthRevenue = bookingRepository.sumRevenueByPartner(
                BookingStatus.CONFIRMED, currentMonthStart, now, partnerId);
        BigDecimal previousMonthRevenue = bookingRepository.sumRevenueByPartner(
                BookingStatus.CONFIRMED, previousMonthStart, previousMonthEnd, partnerId);

        long currentMonthBookings = bookingRepository.countByStatusAndPeriodAndPartner(
                BookingStatus.CONFIRMED, currentMonthStart, now, partnerId);
        long previousMonthBookings = bookingRepository.countByStatusAndPeriodAndPartner(
                BookingStatus.CONFIRMED, previousMonthStart, previousMonthEnd, partnerId);

        double revenueChange = percentChange(previousMonthRevenue, currentMonthRevenue);
        double bookingChange = percentChange(
                BigDecimal.valueOf(previousMonthBookings), BigDecimal.valueOf(currentMonthBookings));

        List<PopularListingResponse> popular = bookingItemRepository.popularListings(partnerId, from, to)
                .stream()
                .limit(10)
                .map(row -> PopularListingResponse.builder()
                        .inventoryId((UUID) row[0])
                        .name((String) row[1])
                        .bookingCount((Long) row[2])
                        .revenue((BigDecimal) row[3])
                        .build())
                .toList();

        Map<String, BigDecimal> revenueByListing = new LinkedHashMap<>();
        for (Object[] row : bookingItemRepository.revenueByListing(partnerId, from, to)) {
            revenueByListing.put((String) row[0], (BigDecimal) row[1]);
        }

        BigDecimal avgValue = bookingRepository.avgBookingValueByPartner(partnerId, from, to);
        long totalInquiries = bookingRepository.countByPartner(partnerId);
        long confirmed = bookingRepository.countByPartnerAndStatus(partnerId, BookingStatus.CONFIRMED)
                + bookingRepository.countByPartnerAndStatus(partnerId, BookingStatus.CHECKED_IN)
                + bookingRepository.countByPartnerAndStatus(partnerId, BookingStatus.CHECKED_OUT)
                + bookingRepository.countByPartnerAndStatus(partnerId, BookingStatus.COMPLETED);
        double conversion = totalInquiries > 0 ? (double) confirmed / totalInquiries : 0;

        List<TrendPointResponse> occupancyTrend = buildOccupancyTrend(from, to, partnerId);

        return PartnerAnalyticsResponse.builder()
                .monthlyRevenue(currentMonthRevenue != null ? currentMonthRevenue : BigDecimal.ZERO)
                .previousMonthRevenue(previousMonthRevenue != null ? previousMonthRevenue : BigDecimal.ZERO)
                .revenueChangePercent(revenueChange)
                .bookingTrends(base.getTrends())
                .occupancyTrend(occupancyTrend)
                .popularListings(popular)
                .averageBookingValue(avgValue != null ? avgValue : BigDecimal.ZERO)
                .conversionRate(Math.round(conversion * 10000.0) / 10000.0)
                .revenueByListing(revenueByListing)
                .monthlyComparison(MonthlyComparisonResponse.builder()
                        .currentMonthRevenue(currentMonthRevenue != null ? currentMonthRevenue : BigDecimal.ZERO)
                        .previousMonthRevenue(previousMonthRevenue != null ? previousMonthRevenue : BigDecimal.ZERO)
                        .currentMonthBookings(currentMonthBookings)
                        .previousMonthBookings(previousMonthBookings)
                        .revenueChangePercent(revenueChange)
                        .bookingChangePercent(bookingChange)
                        .build())
                .build();
    }

    private List<TrendPointResponse> buildOccupancyTrend(Instant from, Instant to, UUID partnerId) {
        List<TrendPointResponse> trends = new ArrayList<>();
        long inventories = inventoryRepository.countByPartner(partnerId);
        if (inventories == 0) return trends;
        Instant cursor = from;
        while (cursor.isBefore(to)) {
            Instant next = cursor.plus(7, ChronoUnit.DAYS);
            if (next.isAfter(to)) next = to;
            long confirmed = bookingRepository.countByStatusAndPeriodAndPartner(
                    BookingStatus.CONFIRMED, cursor, next, partnerId);
            double rate = BigDecimal.valueOf(confirmed)
                    .divide(BigDecimal.valueOf(inventories), 4, RoundingMode.HALF_UP)
                    .doubleValue();
            trends.add(TrendPointResponse.builder()
                    .periodStart(cursor)
                    .bookingCount(confirmed)
                    .revenue(BigDecimal.valueOf(rate))
                    .build());
            cursor = next;
        }
        return trends;
    }

    private double percentChange(BigDecimal previous, BigDecimal current) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return current != null && current.compareTo(BigDecimal.ZERO) > 0 ? 100.0 : 0.0;
        }
        return current.subtract(previous)
                .divide(previous, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue();
    }
}
