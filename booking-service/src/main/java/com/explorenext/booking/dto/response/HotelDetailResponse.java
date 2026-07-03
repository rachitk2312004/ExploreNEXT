package com.explorenext.booking.dto.response;

import lombok.*;

import java.util.List;

/** Public guest hotel page payload: hotel + images + rooms + reviews + rating. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelDetailResponse {
    private HotelResponse hotel;
    private List<HotelRoomResponse> rooms;
    private List<PropertyImageResponse> images;
    private List<AmenityResponse> amenities;
    private Double averageRating;
    private long reviewCount;
    private List<PropertyReviewResponse> recentReviews;
}
