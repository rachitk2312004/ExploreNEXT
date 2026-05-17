package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.AnalyticsPeriodRequest;
import com.explorenext.booking.dto.response.AnalyticsResponse;
import com.explorenext.booking.dto.response.TrendPointResponse;
import com.explorenext.booking.enums.BookingStatus;
import com.explorenext.booking.repository.BookingRepository;
import com.explorenext.booking.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private final BookingRepository bookingRepository;
    private final InventoryRepository inventoryRepository;
    public AnalyticsResponse getAnalytics(AnalyticsPeriodRequest req) {
        Instant from = req.getFrom() != null ? req.getFrom() : Instant.now().minus(30, ChronoUnit.DAYS);
        Instant to = req.getTo() != null ? req.getTo() : Instant.now();
        BigDecimal revenue = bookingRepository.sumRevenue(BookingStatus.CONFIRMED, from, to);
        long confirmed = bookingRepository.countByStatusAndPeriod(BookingStatus.CONFIRMED, from, to);
        long cancelled = bookingRepository.countByStatusAndPeriod(BookingStatus.CANCELLED, from, to);
        double occupancy = computeOccupancy(from, to);
        List<TrendPointResponse> trends = buildTrends(from, to);
        return AnalyticsResponse.builder()
                .totalRevenue(revenue != null ? revenue : BigDecimal.ZERO)
                .confirmedBookings(confirmed)
                .cancelledBookings(cancelled)
                .occupancyRate(occupancy)
                .trends(trends)
                .revenueByType(new HashMap<>())
                .build();
    }

    private double computeOccupancy(Instant from, Instant to) {
        long inventories = inventoryRepository.count();
        if (inventories == 0) {
            return 0;
        }
        long confirmed = bookingRepository.countByStatusAndPeriod(BookingStatus.CONFIRMED, from, to);
        return BigDecimal.valueOf(confirmed)
                .divide(BigDecimal.valueOf(inventories), 4, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private List<TrendPointResponse> buildTrends(Instant from, Instant to) {
        List<TrendPointResponse> trends = new ArrayList<>();
        Instant cursor = from;
        while (cursor.isBefore(to)) {
            Instant next = cursor.plus(7, ChronoUnit.DAYS);
            if (next.isAfter(to)) {
                next = to;
            }
            BigDecimal periodRevenue = bookingRepository.sumRevenue(BookingStatus.CONFIRMED, cursor, next);
            long count = bookingRepository.countByStatusAndPeriod(BookingStatus.CONFIRMED, cursor, next);
            trends.add(TrendPointResponse.builder()
                    .periodStart(cursor)
                    .bookingCount(count)
                    .revenue(periodRevenue != null ? periodRevenue : BigDecimal.ZERO)
                    .build());
            cursor = next;
        }
        return trends;
    }
}
