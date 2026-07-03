package com.explorenext.booking.platform.dto;

import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.enums.RefundType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundResponse {
    private UUID id;
    private PlatformEntityType entityType;
    private UUID bookingId;
    private UUID userId;
    private UUID partnerId;
    private String currency;
    private BigDecimal paidAmount;
    private BigDecimal requestedAmount;
    private BigDecimal approvedAmount;
    private RefundType type;
    private RefundStatus status;
    private String reason;
    private String policyNote;
    private String adminNote;
    private Instant processedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
