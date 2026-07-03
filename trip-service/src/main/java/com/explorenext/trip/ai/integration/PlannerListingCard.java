package com.explorenext.trip.ai.integration;

import com.explorenext.trip.ai.enums.AiEntityType;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class PlannerListingCard {
    private UUID id;
    private UUID partnerId;
    private AiEntityType entityType;
    private String title;
    private String description;
    private String city;
    private BigDecimal pricePerNight;
    private BigDecimal totalPrice;
    private Double rating;
    private String bookingLink;
    private String imageUrl;
}
