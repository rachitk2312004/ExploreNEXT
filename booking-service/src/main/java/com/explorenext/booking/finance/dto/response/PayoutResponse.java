package com.explorenext.booking.finance.dto.response;

import com.explorenext.booking.finance.enums.PayoutRequestStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class PayoutResponse {
    private UUID id;
    private UUID partnerId;
    private UUID walletId;
    private BigDecimal amount;
    private String currency;
    private PayoutRequestStatus status;
    private String bankReference;
    private UUID approvedBy;
    private Instant approvedAt;
    private Instant processedAt;
    private String failureReason;
    private Instant createdAt;
}
