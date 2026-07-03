package com.explorenext.booking.dto.response;

import lombok.*;

import java.util.List;

/** Guest-facing operator page: profile, bookable fleet, and recent reviews. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxiOperatorDetailResponse {
    private TaxiOperatorResponse operator;
    private List<VehicleResponse> vehicles;
    private Double averageRating;
    private long reviewCount;
    private List<PropertyReviewResponse> recentReviews;
}
