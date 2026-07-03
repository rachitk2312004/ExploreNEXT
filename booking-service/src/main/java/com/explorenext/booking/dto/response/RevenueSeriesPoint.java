package com.explorenext.booking.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class RevenueSeriesPoint {
    private String label;
    private BigDecimal revenue;
    private long trips;
}
