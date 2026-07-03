package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Partner house dashboard KPIs + chart series + cleaning schedule, all live. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseDashboardResponse {
    private long totalProperties;
    private long liveProperties;
    /** Booked-nights occupancy over the next 30 days (%). */
    private double occupancyPercent;
    private long bookedNightsNext30;
    private long availableNightsNext30;
    private BigDecimal revenue;
    private double cancellationRate;
    private long totalBookings;
    private long todayCheckIns;
    private long todayCheckOuts;
    private long upcomingStaysCount;
    private List<HouseBookingResponse> upcomingStays;
    private List<CleaningTask> cleaningSchedule;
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

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CleaningTask {
        private UUID bookingId;
        private UUID houseId;
        private String houseName;
        private LocalDate date;
        private String guestName;
    }
}
