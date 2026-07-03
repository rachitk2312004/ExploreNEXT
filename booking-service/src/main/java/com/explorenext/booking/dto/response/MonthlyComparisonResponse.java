package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class MonthlyComparisonResponse {
    private BigDecimal currentMonthRevenue;
    private BigDecimal previousMonthRevenue;
    private long currentMonthBookings;
    private long previousMonthBookings;
    private double revenueChangePercent;
    private double bookingChangePercent;
}
