package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class TrendPointResponse {
    private Instant periodStart;
    private long bookingCount;
    private BigDecimal revenue;
}
