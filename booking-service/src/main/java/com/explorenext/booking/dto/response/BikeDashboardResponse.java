package com.explorenext.booking.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BikeDashboardResponse {
    private BigDecimal revenue, revenueToday;
    private double utilizationPercent, cancellationRate;
    private long activeRentals, upcomingRentals, lateReturns, maintenanceCount;
    private Double averageRating;
    private long reviewCount, completedRentals, cancelledRentals;
    private List<BikeBookingResponse> upcoming;
    private List<RevenueSeriesPoint> revenueSeries;
    private List<PropertyReviewResponse> recentReviews;
}
