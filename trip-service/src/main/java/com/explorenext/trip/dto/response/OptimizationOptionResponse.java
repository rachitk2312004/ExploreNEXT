package com.explorenext.trip.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OptimizationOptionResponse {
    private String code;
    private String title;
    private String description;
    private BigDecimal estimatedSavings;
}
