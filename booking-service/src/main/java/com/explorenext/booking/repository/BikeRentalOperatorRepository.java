package com.explorenext.booking.repository;

import com.explorenext.booking.entity.BikeRentalOperator;
import com.explorenext.booking.enums.PropertyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BikeRentalOperatorRepository extends JpaRepository<BikeRentalOperator, UUID> {
    List<BikeRentalOperator> findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId);
    Optional<BikeRentalOperator> findByIdAndDeletedFalse(UUID id);
    Page<BikeRentalOperator> findByStatusAndDeletedFalse(PropertyStatus status, Pageable pageable);
    Page<BikeRentalOperator> findByDeletedFalse(Pageable pageable);
}
