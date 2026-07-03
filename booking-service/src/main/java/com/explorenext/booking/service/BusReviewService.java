package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.dto.request.PropertyReviewRequest;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PropertyReviewResponse;
import com.explorenext.booking.entity.*;
import com.explorenext.booking.enums.BusBookingStatus;
import com.explorenext.booking.enums.NotificationType;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.BusBookingRepository;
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

@Service
@RequiredArgsConstructor
public class BusReviewService {
    private final PropertyReviewRepository reviewRepository;
    private final BusBookingRepository bookingRepository;
    private final BusOperatorService operatorService;
    private final NotificationService notificationService;
    private final HotelMapper mapper;
    private final AppProperties props;

    @Transactional
    public PropertyReviewResponse create(UUID userId, String guestName, UUID operatorId, PropertyReviewRequest req) {
        BusOperator op = operatorService.requireOperator(operatorId);
        boolean traveled = bookingRepository.existsByUserIdAndOperator_IdAndStatusAndDeletedFalse(
                userId, operatorId, BusBookingStatus.COMPLETED);
        if (!traveled) {
            throw new BookingException("Only guests who completed a trip can review", HttpStatus.FORBIDDEN);
        }
        if (reviewRepository.existsByPropertyTypeAndPropertyIdAndUserIdAndDeletedFalse(
                BusOperatorService.PROPERTY_TYPE, operatorId, userId)) {
            throw new BookingException("You have already reviewed this operator", HttpStatus.CONFLICT);
        }
        PropertyReview review = PropertyReview.builder()
                .propertyType(BusOperatorService.PROPERTY_TYPE)
                .propertyId(operatorId)
                .userId(userId)
                .guestName(guestName)
                .build();
        applyRatings(review, req);
        review = reviewRepository.save(review);
        notificationService.notify(op.getPartner().getUserId(), NotificationType.REVIEW_RECEIVED,
                "New review", op.getName() + " received a " + req.getRating() + "★ review.", operatorId);
        return mapper.toReview(review);
    }

    public PageResponse<PropertyReviewResponse> list(UUID operatorId, int page, int size) {
        return PageResponse.from(reviewRepository.findByPropertyTypeAndPropertyIdAndDeletedFalse(
                        BusOperatorService.PROPERTY_TYPE, operatorId,
                        PageRequest.of(page, Math.min(size, 50), Sort.by("createdAt").descending()))
                .map(mapper::toReview));
    }

    @Transactional
    public PropertyReviewResponse reply(Partner partner, UUID reviewId, String reply) {
        PropertyReview review = reviewRepository.findByIdAndDeletedFalse(reviewId)
                .orElseThrow(() -> new BookingException("Review not found", HttpStatus.NOT_FOUND));
        operatorService.requireOwned(partner, review.getPropertyId());
        review.setPartnerReply(reply);
        review.setPartnerRepliedAt(Instant.now());
        return mapper.toReview(reviewRepository.save(review));
    }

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
            throw new BookingException("At most " + props.getReview().getMaxPhotos() + " photos per review", HttpStatus.BAD_REQUEST);
        }
        review.setPhotos(mapper.listToCsv(photos));
    }
}
