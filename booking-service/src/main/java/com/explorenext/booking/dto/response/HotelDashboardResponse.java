package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/** Partner hotel dashboard KPIs + chart series, all from live data. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelDashboardResponse {
    private long totalRooms;
    private long availableRooms;
    private long occupiedRooms;
    private double occupancyPercent;
    private long todayCheckIns;
    private long todayCheckOuts;
    private BigDecimal revenue;
    private BigDecimal adr;
    private BigDecimal revPar;
    private double cancellationRate;
    private long totalBookings;
    private long upcomingBookingsCount;
    private List<HotelBookingResponse> upcomingBookings;
    private List<PropertyReviewResponse> recentReviews;
    private List<RevenuePoint> revenueSeries;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevenuePoint {
        private String label;
        private BigDecimal revenue;
        private long bookings;
    }
}
