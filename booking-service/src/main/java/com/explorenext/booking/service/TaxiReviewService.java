package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.PropertyReviewRequest;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PropertyReview;
import com.explorenext.booking.entity.TaxiOperator;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.enums.RideStatus;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.PropertyReviewRepository;
import com.explorenext.booking.repository.TaxiBookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Reviews for taxi operators. Reuses the shared {@link PropertyReview} model and
 * {@link HotelMapper}; only the eligibility/ownership wiring is taxi-specific.
 */
@Service
@RequiredArgsConstructor
public class TaxiReviewService {
    private final PropertyReviewRepository reviewRepository;
    private final TaxiBookingRepository bookingRepository;
    private final TaxiOperatorService operatorService;
    private final NotificationService notificationService;
    private final HotelMapper mapper;
    private final AppProperties props;

    @Transactional
    public PropertyReviewResponse create(UUID userId, String guestName, UUID operatorId, PropertyReviewRequest req) {
        TaxiOperator operator = operatorService.requireOperator(operatorId);
        boolean rode = bookingRepository.existsByUserIdAndOperatorIdAndStatusAndDeletedFalse(
                userId, operatorId, RideStatus.RIDE_COMPLETED);
        if (!rode) {
            throw new BookingException("Only guests who completed a ride can review", HttpStatus.FORBIDDEN);
        }
        if (reviewRepository.existsByPropertyTypeAndPropertyIdAndUserIdAndDeletedFalse(
                TaxiOperatorService.PROPERTY_TYPE, operatorId, userId)) {
            throw new BookingException("You have already reviewed this operator", HttpStatus.CONFLICT);
        }
        PropertyReview review = PropertyReview.builder()
                .propertyType(TaxiOperatorService.PROPERTY_TYPE)
                .propertyId(operatorId)
                .userId(userId)
                .guestName(guestName)
                .build();
        applyRatings(review, req);
        review = reviewRepository.save(review);
        notificationService.notify(operator.getPartner().getUserId(), NotificationType.REVIEW_RECEIVED,
                "New review", operator.getName() + " received a " + req.getRating() + "★ review.", operatorId);
        return mapper.toReview(review);
    }

    @Transactional
    public PropertyReviewResponse updateByGuest(UUID userId, UUID reviewId, PropertyReviewRequest req) {
        PropertyReview review = requireOwnReviewWithinWindow(userId, reviewId);
        applyRatings(review, req);
        return mapper.toReview(reviewRepository.save(review));
    }

    @Transactional
    public void deleteByGuest(UUID userId, UUID reviewId) {
        PropertyReview review = requireOwnReviewWithinWindow(userId, reviewId);
        review.setDeleted(true);
        review.setDeletedAt(Instant.now());
        reviewRepository.save(review);
    }

    public PageResponse<PropertyReviewResponse> list(UUID operatorId, int page, int size) {
        return PageResponse.from(reviewRepository.findByPropertyTypeAndPropertyIdAndDeletedFalse(
                        TaxiOperatorService.PROPERTY_TYPE, operatorId,
                        PageRequest.of(page, Math.min(size, 50), Sort.by("createdAt").descending()))
                .map(mapper::toReview));
    }

    @Transactional
    public PropertyReviewResponse reply(Partner partner, UUID reviewId, String reply) {
        PropertyReview review = requirePartnerReview(partner, reviewId);
        review.setPartnerReply(reply);
        review.setPartnerRepliedAt(Instant.now());
        return mapper.toReview(reviewRepository.save(review));
    }

    @Transactional
    public PropertyReviewResponse deleteReply(Partner partner, UUID reviewId) {
        PropertyReview review = requirePartnerReview(partner, reviewId);
        review.setPartnerReply(null);
        review.setPartnerRepliedAt(null);
        return mapper.toReview(reviewRepository.save(review));
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private void applyRatings(PropertyReview review, PropertyReviewRequest req) {
        review.setRating(req.getRating());
        review.setCleanliness(req.getCleanliness());
        review.setLocation(req.getLocation());
        review.setStaff(req.getStaff());
        review.setFacilities(req.getFacilities());
        review.setValue(req.getValue());
        review.setComment(req.getComment());
        List<String> photos = req.getPhotos();
        if (photos != null && photos.size() > props.getReview().getMaxPhotos()) {
            throw new BookingException("At most " + props.getReview().getMaxPhotos() + " photos per review",
                    HttpStatus.BAD_REQUEST);
        }
        review.setPhotos(mapper.listToCsv(photos));
    }

    private PropertyReview requireOwnReviewWithinWindow(UUID userId, UUID reviewId) {
        PropertyReview review = reviewRepository.findByIdAndDeletedFalse(reviewId)
                .orElseThrow(() -> new BookingException("Review not found", HttpStatus.NOT_FOUND));
        if (!review.getUserId().equals(userId)) {
            throw new BookingException("Not your review", HttpStatus.FORBIDDEN);
        }
        Instant deadline = review.getCreatedAt().plus(Duration.ofHours(props.getReview().getEditWindowHours()));
        if (Instant.now().isAfter(deadline)) {
            throw new BookingException("The edit window for this review has closed", HttpStatus.BAD_REQUEST);
        }
        return review;
    }

    private PropertyReview requirePartnerReview(Partner partner, UUID reviewId) {
        PropertyReview review = reviewRepository.findByIdAndDeletedFalse(reviewId)
                .orElseThrow(() -> new BookingException("Review not found", HttpStatus.NOT_FOUND));
        operatorService.requireOwned(partner, review.getPropertyId());
        return review;
    }
}
