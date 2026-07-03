package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Hotel;
import com.explorenext.booking.enums.PropertyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HotelRepository extends JpaRepository<Hotel, UUID> {
    Optional<Hotel> findByIdAndDeletedFalse(UUID id);
    List<Hotel> findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId);
    Page<Hotel> findByStatusAndDeletedFalse(PropertyStatus status, Pageable pageable);

    @Query("""
            SELECT h FROM Hotel h
            WHERE h.deleted = false AND h.status = :status
              AND (:city IS NULL OR LOWER(h.city) = LOWER(:city))
              AND (:minStar IS NULL OR h.starRating >= :minStar)
            """)
    Page<Hotel> search(@Param("status") PropertyStatus status,
                       @Param("city") String city,
                       @Param("minStar") Integer minStar,
                       Pageable pageable);
}
