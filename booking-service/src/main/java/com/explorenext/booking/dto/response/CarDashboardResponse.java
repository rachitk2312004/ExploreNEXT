package com.explorenext.booking.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CarDashboardResponse {
    private BigDecimal revenue, revenueToday;
    private double utilizationPercent, cancellationRate;
    private long activeRentals, upcomingRentals, lateReturns, maintenanceCount;
    private Double averageRating;
    private long reviewCount, completedRentals, cancelledRentals;
    private List<CarBookingResponse> upcoming;
    private List<RevenueSeriesPoint> revenueSeries;
    private List<PropertyReviewResponse> recentReviews;
}
