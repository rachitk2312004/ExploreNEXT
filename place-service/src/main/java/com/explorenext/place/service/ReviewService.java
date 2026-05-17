package com.explorenext.place.service;

import com.explorenext.place.dto.request.CreateReviewRequest;
import com.explorenext.place.dto.response.ReviewResponse;
import com.explorenext.place.entity.Place;
import com.explorenext.place.entity.Review;
import com.explorenext.place.enums.ModerationStatus;
import com.explorenext.place.exception.PlaceException;
import com.explorenext.place.mapper.PlaceMapper;
import com.explorenext.place.repository.PlaceRepository;
import com.explorenext.place.repository.ReviewRepository;
import com.explorenext.place.repository.ModerationLogRepository;
import com.explorenext.place.repository.UserPlaceVisitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final PlaceRepository placeRepository;
    private final UserPlaceVisitRepository visitRepository;
    private final PlaceMapper placeMapper;
    private final ModerationLogRepository moderationLogRepository;

    @Transactional
    public ReviewResponse create(UUID placeId, CreateReviewRequest req, UUID userId, boolean isPremium) {
        if (!isPremium) {
            throw new PlaceException("Premium subscription required to review", HttpStatus.FORBIDDEN);
        }
        if (!visitRepository.existsByUserIdAndPlaceIdAndDeletedFalse(userId, placeId)) {
            throw new PlaceException("You can only review places visited through Explore Next", HttpStatus.FORBIDDEN);
        }
        if (reviewRepository.existsByPlaceIdAndUserIdAndDeletedFalse(placeId, userId)) {
            throw new PlaceException("You already reviewed this place", HttpStatus.CONFLICT);
        }
        Place place = placeRepository.findById(placeId)
                .orElseThrow(() -> new PlaceException("Place not found", HttpStatus.NOT_FOUND));
        Review review = Review.builder().place(place).userId(userId)
                .rating(req.getRating()).title(req.getTitle()).content(req.getContent())
                .status(ModerationStatus.PENDING).build();
        review = reviewRepository.save(review);
        return placeMapper.toReview(review);
    }

    @Transactional
    public ReviewResponse moderateReview(UUID reviewId, boolean approved, String reason, UUID adminId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new PlaceException("Review not found", HttpStatus.NOT_FOUND));
        String prev = review.getStatus().name();
        review.setStatus(approved ? ModerationStatus.APPROVED : ModerationStatus.REJECTED);
        reviewRepository.save(review);
        if (approved) recalculateRatings(review.getPlace());
        moderationLogRepository.save(com.explorenext.place.entity.ModerationLog.builder()
                .entityType("REVIEW").entityId(reviewId).action("MODERATE")
                .performedBy(adminId).reason(reason).previousStatus(prev)
                .newStatus(review.getStatus().name()).build());
        return placeMapper.toReview(review);
    }

    private void recalculateRatings(Place place) {
        var approved = reviewRepository.findByPlaceIdAndStatusAndDeletedFalse(
                place.getId(), ModerationStatus.APPROVED, org.springframework.data.domain.PageRequest.of(0, 10000));
        int[] counts = new int[6];
        int total = 0;
        double sum = 0;
        for (Review r : approved.getContent()) {
            counts[r.getRating()]++;
            sum += r.getRating();
            total++;
        }
        place.setRating1(counts[1]); place.setRating2(counts[2]); place.setRating3(counts[3]);
        place.setRating4(counts[4]); place.setRating5(counts[5]);
        place.setTotalReviews(total);
        place.setAverageRating(total == 0 ? BigDecimal.ZERO :
                BigDecimal.valueOf(sum / total).setScale(2, RoundingMode.HALF_UP));
        placeRepository.save(place);
    }
}
