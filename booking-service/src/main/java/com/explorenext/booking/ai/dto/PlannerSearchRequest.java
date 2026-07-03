package com.explorenext.booking.ai.dto;

import com.explorenext.booking.platform.enums.PlatformEntityType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlannerSearchRequest {
    private String city;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private Integer guests;
    private BigDecimal maxBudget;
    private Instant pickupAt;
    private Instant returnAt;
    private String origin;
    private String destination;
    private LocalDate travelDate;
    /** When empty, all verticals are searched. */
    private Set<PlatformEntityType> includeVerticals;
    @Builder.Default
    private int limitPerVertical = 5;
}
