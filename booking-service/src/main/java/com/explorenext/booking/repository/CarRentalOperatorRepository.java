package com.explorenext.booking.repository;

import com.explorenext.booking.entity.CarRentalOperator;
import com.explorenext.booking.enums.PropertyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CarRentalOperatorRepository extends JpaRepository<CarRentalOperator, UUID> {
    List<CarRentalOperator> findByPartner_IdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId);
    Optional<CarRentalOperator> findByIdAndDeletedFalse(UUID id);
    Page<CarRentalOperator> findByStatusAndDeletedFalse(PropertyStatus status, Pageable pageable);
    Page<CarRentalOperator> findByDeletedFalse(Pageable pageable);
}
