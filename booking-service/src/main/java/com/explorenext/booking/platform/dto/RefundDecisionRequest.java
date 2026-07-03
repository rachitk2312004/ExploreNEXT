package com.explorenext.booking.platform.dto;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefundDecisionRequest {
    @Size(max = 2000)
    private String note;
    /** Optional override; when null the policy-computed requested amount is used. */
    @PositiveOrZero
    private BigDecimal amount;
}
