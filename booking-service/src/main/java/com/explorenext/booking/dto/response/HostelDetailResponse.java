package com.explorenext.booking.dto.response;

import lombok.*;

import java.util.List;

/** Public guest hostel page payload: hostel + dorms + private rooms + reviews. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HostelDetailResponse {
    private HostelResponse hostel;
    private List<HostelDormResponse> dorms;
    private List<HostelPrivateRoomResponse> privateRooms;
    private List<PropertyImageResponse> images;
    private List<AmenityResponse> amenities;
    private Double averageRating;
    private long reviewCount;
    private List<PropertyReviewResponse> recentReviews;
}
