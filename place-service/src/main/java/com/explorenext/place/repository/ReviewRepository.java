package com.explorenext.place.repository;

import com.explorenext.place.entity.Review;
import com.explorenext.place.enums.ModerationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Page<Review> findByPlaceIdAndStatusAndDeletedFalse(UUID placeId, ModerationStatus status, Pageable pageable);
    Page<Review> findByStatusAndDeletedFalse(ModerationStatus status, Pageable pageable);
    boolean existsByPlaceIdAndUserIdAndDeletedFalse(UUID placeId, UUID userId);
}
