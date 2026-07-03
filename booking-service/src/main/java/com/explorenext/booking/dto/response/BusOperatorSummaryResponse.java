package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BusOperatorSummaryResponse {
    private UUID id;
    private String name;
    private String baseRegion;
    private String thumbnailUrl;
    private boolean featured;
    private Double averageRating;
    private long reviewCount;
    private List<BusType> busTypes;
    private BigDecimal startingFare;
    private int upcomingTrips;
}
