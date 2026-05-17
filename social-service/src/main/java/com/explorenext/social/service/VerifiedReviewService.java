package com.explorenext.social.service;

import com.explorenext.social.dto.request.CreateVerifiedReviewRequest;
import com.explorenext.social.dto.response.VerifiedReviewResponse;
import com.explorenext.social.entity.VerifiedReview;
import com.explorenext.social.enums.ReviewStatus;
import com.explorenext.social.exception.SocialException;
import com.explorenext.social.repository.VerifiedReviewRepository;
import com.explorenext.social.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VerifiedReviewService {
    private final VerifiedReviewRepository reviewRepository;
    private final BookingEligibilityClient bookingEligibilityClient;
    private final SocialMapper mapper;
    private final UserStatusGuard userStatusGuard;

    @Transactional
    public VerifiedReviewResponse submit(UUID userId, CreateVerifiedReviewRequest request) {
        userStatusGuard.ensureActive(userId);
        boolean premium = SecurityUtils.hasRole("SUBSCRIBED_USER") || SecurityUtils.hasRole("PREMIUM");
        if (!premium) {
            throw new SocialException("Premium subscription required for verified reviews", HttpStatus.FORBIDDEN);
        }
        if (!bookingEligibilityClient.hasCompletedBooking(userId, request.getBookingId())) {
            throw new SocialException("Completed booking required for verified review", HttpStatus.FORBIDDEN);
        }
        VerifiedReview review = VerifiedReview.builder()
                .userId(userId)
                .placeId(request.getPlaceId())
                .placeName(request.getPlaceName())
                .placeSlug(request.getPlaceSlug())
                .bookingId(request.getBookingId())
                .rating(request.getRating())
                .title(request.getTitle())
                .body(request.getBody())
                .mediaUrls(request.getMediaUrls())
                .travelTips(request.getTravelTips())
                .status(ReviewStatus.PENDING)
                .verifiedTraveler(true)
                .build();
        return mapper.toReview(reviewRepository.save(review));
    }

    public List<VerifiedReviewResponse> byPlace(UUID placeId) {
        return reviewRepository.findByPlaceIdAndStatusAndDeletedFalseOrderByCreatedAtDesc(placeId, ReviewStatus.APPROVED)
                .stream().map(mapper::toReview).toList();
    }

    public List<VerifiedReviewResponse> byPlaceSlug(String slug) {
        return reviewRepository.findByPlaceSlugAndStatusAndDeletedFalseOrderByCreatedAtDesc(slug, ReviewStatus.APPROVED)
                .stream().map(mapper::toReview).toList();
    }
}
