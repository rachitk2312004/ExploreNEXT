package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.AnalyticsPeriodRequest;
import com.explorenext.booking.dto.response.BookingResponse;
import com.explorenext.booking.dto.response.PartnerDashboardResponse;
import com.explorenext.booking.dto.response.PartnerReviewResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.enums.BookingStatus;
import com.explorenext.booking.enums.InventoryStatus;
import com.explorenext.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerDashboardService {
    private final InventoryRepository inventoryRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;
    private final AnalyticsService analyticsService;
    private final BookingMapper mapper;

    @Transactional(readOnly = true)
    public PartnerDashboardResponse getDashboard(Partner partner) {
        UUID partnerId = partner.getId();
        Instant monthStart = ZonedDateTime.now(ZoneOffset.UTC).withDayOfMonth(1).toInstant();
        Instant now = Instant.now();

        var periodReq = new AnalyticsPeriodRequest();
        periodReq.setFrom(monthStart);
        periodReq.setTo(now);
        var analytics = analyticsService.getAnalytics(periodReq, partnerId);

        List<BookingResponse> recentBookings = bookingRepository
                .findRecentByPartner(partnerId, PageRequest.of(0, 5))
                .map(mapper::toPartnerBooking)
                .getContent();

        List<PartnerReviewResponse> recentReviews = reviewRepository
                .findRecentByPartner(partnerId, PageRequest.of(0, 5))
                .map(mapper::toReview)
                .getContent();

        Double avgRating = reviewRepository.averageRatingByPartner(partnerId);

        return PartnerDashboardResponse.builder()
                .totalListings(inventoryRepository.countByPartner(partnerId))
                .activeListings(inventoryRepository.countByPartnerAndStatus(partnerId, InventoryStatus.ACTIVE))
                .pendingApprovalListings(inventoryRepository.countByPartnerAndStatus(partnerId, InventoryStatus.DRAFT))
                .totalBookings(bookingRepository.countByPartner(partnerId))
                .monthlyEarnings(analytics.getTotalRevenue())
                .averageRating(avgRating != null ? Math.round(avgRating * 10.0) / 10.0 : null)
                .occupancyRate(analytics.getOccupancyRate())
                .recentBookings(recentBookings)
                .recentReviews(recentReviews)
                .build();
    }
}
