package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class PartnerAnalyticsResponse {
    private BigDecimal monthlyRevenue;
    private BigDecimal previousMonthRevenue;
    private double revenueChangePercent;
    private List<TrendPointResponse> bookingTrends;
    private List<TrendPointResponse> occupancyTrend;
    private List<PopularListingResponse> popularListings;
    private BigDecimal averageBookingValue;
    private double conversionRate;
    private Map<String, BigDecimal> revenueByListing;
    private MonthlyComparisonResponse monthlyComparison;
}
