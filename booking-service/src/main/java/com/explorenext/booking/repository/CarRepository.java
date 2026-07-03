package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Car;
import com.explorenext.booking.enums.CarFleetStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CarRepository extends JpaRepository<Car, UUID> {
    List<Car> findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(UUID operatorId);
    Optional<Car> findByIdAndOperator_IdAndDeletedFalse(UUID id, UUID operatorId);
    long countByOperator_IdAndDeletedFalse(UUID operatorId);
    List<Car> findByOperator_IdAndDeletedFalseAndStatusAndVisibleTrue(UUID operatorId, CarFleetStatus status);
}
