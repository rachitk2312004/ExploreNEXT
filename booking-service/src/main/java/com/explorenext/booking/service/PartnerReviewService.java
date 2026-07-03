package com.explorenext.booking.service;

import com.explorenext.booking.dto.request.PartnerPageRequest;
import com.explorenext.booking.dto.request.ReviewReplyRequest;
import com.explorenext.booking.dto.response.PageResponse;
import com.explorenext.booking.dto.response.PartnerReviewResponse;
import com.explorenext.booking.entity.Partner;
import com.explorenext.booking.entity.Review;
import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartnerReviewService {
    private final ReviewRepository reviewRepository;
    private final BookingMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<PartnerReviewResponse> list(Partner partner, PartnerPageRequest req) {
        var page = reviewRepository.findByPartnerId(partner.getId(), req.toPageable());
        return PageResponse.from(page.map(mapper::toReview));
    }

    @Transactional
    public PartnerReviewResponse reply(Partner partner, UUID reviewId, ReviewReplyRequest req) {
        Review review = reviewRepository.findByIdAndDeletedFalse(reviewId)
                .orElseThrow(() -> new BookingException("Review not found", HttpStatus.NOT_FOUND));
        if (!review.getInventory().getPartner().getId().equals(partner.getId())) {
            throw new BookingException("Not authorized for this review", HttpStatus.FORBIDDEN);
        }
        String sanitized = req.getReply().trim();
        if (sanitized.isBlank()) {
            throw new BookingException("Reply cannot be empty", HttpStatus.BAD_REQUEST);
        }
        review.setPartnerReply(sanitized);
        review.setPartnerRepliedAt(Instant.now());
        return mapper.toReview(reviewRepository.save(review));
    }
}
