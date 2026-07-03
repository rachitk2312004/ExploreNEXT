package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BusDashboardResponse {
    private BigDecimal revenue;
    private BigDecimal revenueToday;
    private long tripsToday;
    private long completedTrips;
    private long cancelledTrips;
    private double occupancyPercent;
    private double cancellationRate;
    private Double averageRating;
    private long reviewCount;
    private List<PopularRouteResponse> popularRoutes;
    private List<BusTripResponse> upcomingTrips;
    private List<RevenueSeriesPoint> revenueSeries;
    private List<PropertyReviewResponse> recentReviews;
}
