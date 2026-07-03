package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Vehicle;
import com.explorenext.booking.enums.VehicleStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {
    Optional<Vehicle> findByIdAndDeletedFalse(UUID id);

    List<Vehicle> findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(UUID operatorId);

    List<Vehicle> findByOperator_IdAndDeletedFalseAndStatusAndVisibleTrue(UUID operatorId, VehicleStatus status);

    long countByOperator_IdAndDeletedFalse(UUID operatorId);
}
