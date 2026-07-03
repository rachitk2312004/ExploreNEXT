package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.*;
import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BusResponse {
    private UUID id;
    private UUID operatorId;
    private String name;
    private String registrationNumber;
    private BusType busType;
    private int capacity;
    private List<String> amenities;
    private SeatLayoutType layoutType;
    private List<SeatDefinitionResponse> seats;
    private BusFleetStatus status;
    private boolean visible;
    private String coverImageUrl;
    private List<PropertyImageResponse> images;
    private Instant createdAt;
}
