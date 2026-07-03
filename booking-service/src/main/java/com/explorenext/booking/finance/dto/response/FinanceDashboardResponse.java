package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.ReportingPeriod;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class FinanceDashboardResponse {
    private ReportingPeriod period;
    private Instant from;
    private Instant to;
    private BigDecimal revenue;
    private BigDecimal commission;
    private BigDecimal settlements;
    private BigDecimal refunds;
    private BigDecimal taxes;
    private BigDecimal partnerEarnings;
    private long orderCount;
    private long paymentCount;
}
