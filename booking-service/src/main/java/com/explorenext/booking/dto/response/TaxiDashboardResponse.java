package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/** Partner taxi dashboard KPIs computed from live rides, fleet, and reviews. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxiDashboardResponse {
    private long totalVehicles;
    private long activeVehicles;
    private long totalDrivers;
    private long availableDrivers;

    private long tripsToday;
    private long upcomingTrips;
    private long cancelledTrips;
    private long completedTrips;
    private long inProgressTrips;

    private BigDecimal revenue;
    private BigDecimal revenueToday;
    /** Percent of vehicles currently on an active ride. */
    private double vehicleUtilization;
    /** Percent of available drivers currently on an active ride. */
    private double driverUtilization;
    private double cancellationRate;
    private Double averageRating;
    private long reviewCount;

    private List<TaxiBookingResponse> upcoming;
    private List<PropertyReviewResponse> recentReviews;
    private List<RevenuePoint> revenueSeries;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevenuePoint {
        private String label;
        private BigDecimal revenue;
        private long trips;
    }
}
