package com.explorenext.trip.repository;

import com.explorenext.trip.entity.BudgetEstimation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BudgetEstimationRepository extends JpaRepository<BudgetEstimation, UUID> {
    Optional<BudgetEstimation> findByTripIdAndDeletedFalse(UUID tripId);
}
