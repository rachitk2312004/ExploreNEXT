package com.explorenext.booking.repository;

import com.explorenext.booking.entity.BusOperator;
import com.explorenext.booking.enums.PropertyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BusOperatorRepository extends JpaRepository<BusOperator, UUID> {
    List<BusOperator> findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId);

    Optional<BusOperator> findByIdAndDeletedFalse(UUID id);

    Page<BusOperator> findByStatusAndDeletedFalse(PropertyStatus status, Pageable pageable);

    Page<BusOperator> findByDeletedFalse(Pageable pageable);

    long countByPartner_IdAndDeletedFalse(UUID partnerId);
}
