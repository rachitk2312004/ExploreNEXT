package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.ReportingPeriod;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class PartnerFinanceDashboardResponse {
    private UUID partnerId;
    private ReportingPeriod period;
    private Instant from;
    private Instant to;
    private BigDecimal grossEarnings;
    private BigDecimal platformFees;
    private BigDecimal settlementsPaid;
    private BigDecimal pendingSettlements;
    private BigDecimal withdrawableBalance;
    private long bookingCount;
}
