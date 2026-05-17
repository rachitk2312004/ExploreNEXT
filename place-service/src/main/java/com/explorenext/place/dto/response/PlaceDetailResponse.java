package com.explorenext.place.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PlaceDetailResponse {
    private UUID id;
    private String name;
    private String slug;
    private String shortDescription;
    private String fullDescription;
    private String address;
    private String landmark;
    private String city;
    private String district;
    private String state;
    private String country;
    private Double latitude;
    private Double longitude;
    private String googleMapsLink;
    private String websiteUrl;
    private String contactNumber;
    private boolean verified;
    private BigDecimal averageRating;
    private int totalReviews;
    private RatingDistribution ratingDistribution;
    private List<CategoryResponse> categories;
    private List<MediaResponse> media;
    private TimingResponse timing;
    private TicketResponse ticket;
    private RestrictionResponse restriction;
    private List<PlaceCardResponse> similarPlaces;
    private List<PlaceCardResponse> nearbyPlaces;
    private List<ReviewResponse> reviews;
    private Boolean openNow;

    @Data @Builder public static class RatingDistribution {
        private int r1, r2, r3, r4, r5;
    }
    @Data @Builder public static class MediaResponse {
        private UUID id; private String url; private String type; private String thumbnailUrl; private int order;
    }
    @Data @Builder public static class TimingResponse {
        private String openingTime; private String closingTime; private String closedDays;
        private String bestVisitTime; private String recommendedDuration;
    }
    @Data @Builder public static class TicketResponse {
        private boolean freeEntry; private String currency;
        private BigDecimal adultPrice; private BigDecimal childPrice;
    }
    @Data @Builder public static class RestrictionResponse {
        private Integer minAge; private Integer maxAge; private String genderRestriction;
        private Boolean petsAllowed; private String accessibilityInfo;
    }
}
