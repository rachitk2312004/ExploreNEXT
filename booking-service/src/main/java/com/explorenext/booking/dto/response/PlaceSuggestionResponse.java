package com.explorenext.booking.dto.response;

import com.explorenext.booking.enums.PlaceSuggestionStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class PlaceSuggestionResponse {
    private UUID id;
    private String name;
    private String address;
    private String city;
    private String state;
    private String description;
    private BigDecimal estimatedPrice;
    private String contactNumber;
    private List<String> images;
    private PlaceSuggestionStatus status;
    private Instant createdAt;
}
