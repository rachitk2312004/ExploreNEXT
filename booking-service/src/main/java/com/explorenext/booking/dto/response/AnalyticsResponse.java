package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class AnalyticsResponse {
    private BigDecimal totalRevenue;
    private long confirmedBookings;
    private long cancelledBookings;
    private double occupancyRate;
    private List<TrendPointResponse> trends;
    private Map<String, BigDecimal> revenueByType;
}
