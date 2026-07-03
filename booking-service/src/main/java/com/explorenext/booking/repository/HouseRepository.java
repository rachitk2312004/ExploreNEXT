package com.explorenext.booking.repository;

import com.explorenext.booking.entity.House;
import com.explorenext.booking.enums.PropertyStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseRepository extends JpaRepository<House, UUID> {
    Optional<House> findByIdAndDeletedFalse(UUID id);

    List<House> findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId);

    Page<House> findByStatusAndDeletedFalse(PropertyStatus status, Pageable pageable);

    /** Pessimistic lock used by the booking engine to serialize concurrent bookings. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM House h WHERE h.id = :id AND h.deleted = false")
    Optional<House> findByIdForUpdate(@Param("id") UUID id);
}
