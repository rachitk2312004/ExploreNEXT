package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.PropertyReviewRequest;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.entity.Hotel;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.PropertyReview;
import com.explorenext.booking.enums.HotelBookingStatus;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.HotelBookingRepository;
import com.explorenext.booking.repository.PropertyReviewRepository;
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
 * Reviews for accommodation properties. Guests with a completed stay create and
 * (within the edit window) update or delete their review; partners reply and may
 * edit/delete that reply. Overall average rating recalculates automatically on
 * read because it is derived via an aggregate query, never stored.
 */
@Service
@RequiredArgsConstructor
public class PropertyReviewService {
    private final PropertyReviewRepository reviewRepository;
    private final HotelBookingRepository bookingRepository;
    private final HotelService hotelService;
    private final NotificationService notificationService;
    private final HotelMapper mapper;
    private final AppProperties props;

    @Transactional
    public PropertyReviewResponse create(UUID userId, String guestName, UUID hotelId, PropertyReviewRequest req) {
        Hotel hotel = hotelService.requireHotel(hotelId);
        boolean stayed = bookingRepository.existsByUserIdAndHotelIdAndStatusAndDeletedFalse(
                userId, hotelId, HotelBookingStatus.CHECKED_OUT);
        if (!stayed) {
            throw new BookingException("Only guests who completed a stay can review", HttpStatus.FORBIDDEN);
        }
        if (reviewRepository.existsByPropertyTypeAndPropertyIdAndUserIdAndDeletedFalse(
                HotelService.PROPERTY_TYPE, hotelId, userId)) {
            throw new BookingException("You have already reviewed this hotel", HttpStatus.CONFLICT);
        }
        PropertyReview review = PropertyReview.builder()
                .propertyType(HotelService.PROPERTY_TYPE)
                .propertyId(hotelId)
                .userId(userId)
                .guestName(guestName)
                .build();
        applyRatings(review, req);
        review = reviewRepository.save(review);
        notificationService.notify(hotel.getPartner().getUserId(), NotificationType.REVIEW_RECEIVED,
                "New review", "Your hotel " + hotel.getName() + " received a " + req.getRating() + "★ review.", hotelId);
        return mapper.toReview(review);
    }

    @Transactional
    public PropertyReviewResponse updateByGuest(UUID userId, UUID reviewId, PropertyReviewRequest req) {
        PropertyReview review = requireOwnReviewWithinWindow(userId, reviewId);
        applyRatings(review, req);
        PropertyReview saved = reviewRepository.save(review);
        hotelService.requireHotel(review.getPropertyId()); // ensures hotel still exists
        notifyPartner(review, NotificationType.REVIEW_UPDATED, "Review updated",
                "A guest updated their review to " + req.getRating() + "★.");
        return mapper.toReview(saved);
    }

    @Transactional
    public void deleteByGuest(UUID userId, UUID reviewId) {
        PropertyReview review = requireOwnReviewWithinWindow(userId, reviewId);
        review.setDeleted(true);
        review.setDeletedAt(Instant.now());
        reviewRepository.save(review);
    }

    public PageResponse<PropertyReviewResponse> list(UUID hotelId, int page, int size) {
        return PageResponse.from(reviewRepository.findByPropertyTypeAndPropertyIdAndDeletedFalse(
                        HotelService.PROPERTY_TYPE, hotelId,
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

    public Double averageRating(UUID hotelId) {
        return reviewRepository.averageRating(HotelService.PROPERTY_TYPE, hotelId);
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
        // Ensure the review belongs to a hotel owned by this partner.
        hotelService.requireOwned(partner, review.getPropertyId());
        return review;
    }

    private void notifyPartner(PropertyReview review, NotificationType type, String title, String body) {
        Hotel hotel = hotelService.requireHotel(review.getPropertyId());
        notificationService.notify(hotel.getPartner().getUserId(), type, title, body, review.getPropertyId());
    }
}
