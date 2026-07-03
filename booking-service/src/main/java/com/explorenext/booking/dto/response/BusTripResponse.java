package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.BusTripStatus;
import com.explorenext.booking.enums.BusType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BusTripResponse {
    private UUID id;
    private UUID routeId;
    private UUID busId;
    private UUID operatorId;
    private String operatorName;
    private String routeName;
    private String origin;
    private String destination;
    private String busName;
    private BusType busType;
    private List<String> amenities;
    private Instant departureAt;
    private Instant arrivalAt;
    private BigDecimal baseFare;
    private BigDecimal sleeperFare;
    private BigDecimal seaterFare;
    private int totalSeats;
    private int availableSeats;
    private BusTripStatus status;
    private UUID recurringGroupId;
    private Instant createdAt;
}
