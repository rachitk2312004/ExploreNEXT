package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Optional<Review> findByIdAndDeletedFalse(UUID id);

    @Query("""
            SELECT r FROM Review r
            WHERE r.deleted = false AND r.inventory.partner.id = :partnerId
            ORDER BY r.createdAt DESC
            """)
    Page<Review> findByPartnerId(@Param("partnerId") UUID partnerId, Pageable pageable);

    @Query("""
            SELECT AVG(r.rating) FROM Review r
            WHERE r.deleted = false AND r.inventory.partner.id = :partnerId
            """)
    Double averageRatingByPartner(@Param("partnerId") UUID partnerId);

    @Query("""
            SELECT r FROM Review r
            WHERE r.deleted = false AND r.inventory.partner.id = :partnerId
            ORDER BY r.createdAt DESC
            """)
    Page<Review> findRecentByPartner(@Param("partnerId") UUID partnerId, Pageable pageable);
}
