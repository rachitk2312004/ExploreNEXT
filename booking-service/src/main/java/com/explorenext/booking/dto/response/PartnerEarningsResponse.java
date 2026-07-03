package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class PartnerEarningsResponse {
    private BigDecimal totalEarnings;
    private BigDecimal pendingPayouts;
    private BigDecimal completedPayouts;
    private List<MonthlyEarningPoint> monthlyBreakdown;
    private PageResponse<TransactionHistoryItem> transactions;
}
