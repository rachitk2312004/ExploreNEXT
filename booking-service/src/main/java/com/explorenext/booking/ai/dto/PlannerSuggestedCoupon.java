package com.explorenext.booking.ai.dto;

import lombok.*;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlannerSuggestedCoupon {
    private String code;
    private BigDecimal discount;
}
