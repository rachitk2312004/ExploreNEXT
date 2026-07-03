package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Driver;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DriverRepository extends JpaRepository<Driver, UUID> {
    Optional<Driver> findByIdAndDeletedFalse(UUID id);

    List<Driver> findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(UUID operatorId);

    long countByOperator_IdAndDeletedFalse(UUID operatorId);

    long countByOperator_IdAndDeletedFalseAndAvailableTrueAndActiveTrue(UUID operatorId);
}
