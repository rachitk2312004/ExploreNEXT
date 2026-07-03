package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Hostel;
import com.explorenext.booking.enums.HostelGenderPolicy;
import com.explorenext.booking.enums.PropertyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HostelRepository extends JpaRepository<Hostel, UUID> {
    Optional<Hostel> findByIdAndDeletedFalse(UUID id);
    List<Hostel> findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId);
    Page<Hostel> findByStatusAndDeletedFalse(PropertyStatus status, Pageable pageable);

    @Query("""
            SELECT h FROM Hostel h
            WHERE h.deleted = false AND h.status = :status
              AND (:city IS NULL OR LOWER(h.city) = LOWER(:city))
              AND (:gender IS NULL OR h.genderPolicy = :gender)
            """)
    Page<Hostel> search(@Param("status") PropertyStatus status,
                        @Param("city") String city,
                        @Param("gender") HostelGenderPolicy gender,
                        Pageable pageable);
}
