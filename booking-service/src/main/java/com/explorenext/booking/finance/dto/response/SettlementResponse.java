package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.SettlementStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class SettlementResponse {
    private UUID id;
    private String settlementNumber;
    private UUID partnerId;
    private UUID orderId;
    private UUID paymentId;
    private String currency;
    private BigDecimal grossAmount;
    private BigDecimal platformFee;
    private BigDecimal commissionAmount;
    private BigDecimal taxAmount;
    private BigDecimal partnerEarnings;
    private SettlementStatus status;
    private Instant scheduledAt;
    private Instant paidAt;
    private String holdReason;
    private Instant createdAt;
}
