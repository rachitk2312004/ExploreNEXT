package com.explorenext.booking.platform.dto;

import com.explorenext.booking.platform.enums.PlatformEntityType;
import com.explorenext.booking.platform.enums.RefundStatus;
import com.explorenext.booking.platform.enums.RefundType;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancellationResult {
    private UUID bookingId;
    private PlatformEntityType entityType;
    private boolean bookingCancelled;
    private boolean alreadyCancelled;
    private UUID refundId;
    private RefundStatus refundStatus;
    private RefundType refundType;
    private BigDecimal paidAmount;
    private BigDecimal refundAmount;
    private String currency;
    private String policyNote;
    private String policyType;
    private String cancellationActor;
    private String message;
}
