package com.explorenext.booking.repository;

import com.explorenext.booking.entity.TaxiOperator;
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

public interface TaxiOperatorRepository extends JpaRepository<TaxiOperator, UUID> {
    Optional<TaxiOperator> findByIdAndDeletedFalse(UUID id);

    List<TaxiOperator> findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId);

    Page<TaxiOperator> findByStatusAndDeletedFalse(PropertyStatus status, Pageable pageable);

    /** Pessimistic lock used during ride assignment to serialize concurrent assignments. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM TaxiOperator o WHERE o.id = :id AND o.deleted = false")
    Optional<TaxiOperator> findByIdForUpdate(@Param("id") UUID id);
}
