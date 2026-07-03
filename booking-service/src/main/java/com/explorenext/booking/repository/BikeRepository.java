package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Bike;
import com.explorenext.booking.enums.BikeFleetStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BikeRepository extends JpaRepository<Bike, UUID> {
    List<Bike> findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(UUID operatorId);
    Optional<Bike> findByIdAndOperator_IdAndDeletedFalse(UUID id, UUID operatorId);
    long countByOperator_IdAndDeletedFalse(UUID operatorId);
    List<Bike> findByOperator_IdAndDeletedFalseAndStatusAndVisibleTrue(UUID operatorId, BikeFleetStatus status);
}
