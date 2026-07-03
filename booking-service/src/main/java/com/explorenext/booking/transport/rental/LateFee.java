package com.explorenext.booking.transport.rental;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

/** Late return fee breakdown. */
@Data
@Builder
public class LateFee {
    private Instant scheduledReturnAt;
    private Instant actualReturnAt;
    private long lateHours;
    private BigDecimal ratePerHour;
    private BigDecimal total;
}
