package com.explorenext.booking.repository;

import com.explorenext.booking.entity.PropertyReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface PropertyReviewRepository extends JpaRepository<PropertyReview, UUID> {
    Page<PropertyReview> findByPropertyTypeAndPropertyIdAndDeletedFalse(String propertyType, UUID propertyId, Pageable pageable);

    @Query("""
            SELECT AVG(r.rating) FROM PropertyReview r
            WHERE r.deleted = false AND r.propertyType = :type AND r.propertyId = :id
            """)
    Double averageRating(@Param("type") String propertyType, @Param("id") UUID propertyId);

    long countByPropertyTypeAndPropertyIdAndDeletedFalse(String propertyType, UUID propertyId);

    boolean existsByPropertyTypeAndPropertyIdAndUserIdAndDeletedFalse(String propertyType, UUID propertyId, UUID userId);

    java.util.Optional<PropertyReview> findByIdAndDeletedFalse(UUID id);

    java.util.List<PropertyReview> findTop20ByPropertyTypeAndPropertyIdInAndDeletedFalseOrderByCreatedAtDesc(
            String propertyType, java.util.List<UUID> propertyIds);
}
