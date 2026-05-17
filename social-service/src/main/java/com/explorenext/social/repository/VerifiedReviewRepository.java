package com.explorenext.social.repository;

import com.explorenext.social.entity.VerifiedReview;
import com.explorenext.social.enums.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VerifiedReviewRepository extends JpaRepository<VerifiedReview, UUID> {
    Page<VerifiedReview> findByStatusAndDeletedFalse(ReviewStatus status, Pageable pageable);
    List<VerifiedReview> findByPlaceIdAndStatusAndDeletedFalseOrderByCreatedAtDesc(UUID placeId, ReviewStatus status);
    List<VerifiedReview> findByPlaceSlugAndStatusAndDeletedFalseOrderByCreatedAtDesc(String placeSlug, ReviewStatus status);
    Optional<VerifiedReview> findByIdAndDeletedFalse(UUID id);
}
