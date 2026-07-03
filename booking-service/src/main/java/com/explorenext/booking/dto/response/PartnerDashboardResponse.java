package com.explorenext.booking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class PartnerDashboardResponse {
    private long totalListings;
    private long activeListings;
    private long pendingApprovalListings;
    private long totalBookings;
    private BigDecimal monthlyEarnings;
    private Double averageRating;
    private double occupancyRate;
    private List<BookingResponse> recentBookings;
    private List<PartnerReviewResponse> recentReviews;
}
