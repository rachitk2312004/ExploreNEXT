package com.explorenext.trip.integration;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
public class PlaceCardDto {
    private UUID id;
    private String name;
    private String slug;
    private String city;
    private String state;
    private BigDecimal averageRating;
    private List<String> categoryNames;
    private String coverImageUrl;
    private boolean verified;
    private boolean freeEntry;
    private Double distanceKm;
    private Boolean openNow;
    private Double latitude;
    private Double longitude;
    private boolean hasVideo;
}
