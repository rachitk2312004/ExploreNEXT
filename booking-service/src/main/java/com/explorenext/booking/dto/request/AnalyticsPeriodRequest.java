package com.explorenext.booking.dto.request;

import lombok.Data;

import java.time.Instant;

@Data
public class AnalyticsPeriodRequest {
    private Instant from;
    private Instant to;
}
