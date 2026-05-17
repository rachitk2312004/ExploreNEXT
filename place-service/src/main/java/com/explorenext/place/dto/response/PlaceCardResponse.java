package com.explorenext.place.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PlaceCardResponse {
    private UUID id;
    private String name;
    private String slug;
    private String shortDescription;
    private String city;
    private String state;
    private BigDecimal averageRating;
    private int totalReviews;
    private List<String> categoryNames;
    private String coverImageUrl;
    private boolean verified;
    private boolean freeEntry;
    private Double distanceKm;
    private Boolean openNow;
    private Double latitude;
    private Double longitude;
    private boolean hasVideo;
    /** Set for admin listings. */
    private String status;
}
