package com.explorenext.booking.dto.response;

import lombok.*;

import java.util.List;

/** Guest house page: full house, gallery, amenity catalog, rating, recent reviews. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HouseDetailResponse {
    private HouseResponse house;
    private List<PropertyImageResponse> images;
    private List<AmenityResponse> amenities;
    private Double averageRating;
    private long reviewCount;
    private List<PropertyReviewResponse> recentReviews;
}
