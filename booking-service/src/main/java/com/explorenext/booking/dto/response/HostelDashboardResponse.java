package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/** Partner hostel dashboard KPIs + chart series, all from live data. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HostelDashboardResponse {
    private long totalBeds;
    private long availableBeds;
    private long occupiedBeds;
    private double occupancyPercent;
    private long totalPrivateRooms;
    private long todayCheckIns;
    private long todayCheckOuts;
    private BigDecimal revenue;
    private double cancellationRate;
    private long totalBookings;
    private long upcomingBookingsCount;
    private List<HostelBookingResponse> upcomingBookings;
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
