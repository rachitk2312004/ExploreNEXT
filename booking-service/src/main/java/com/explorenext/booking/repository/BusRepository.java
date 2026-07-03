package com.explorenext.booking.repository;

import com.explorenext.booking.entity.Bus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BusRepository extends JpaRepository<Bus, UUID> {
    List<Bus> findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(UUID operatorId);

    Optional<Bus> findByIdAndOperator_IdAndDeletedFalse(UUID id, UUID operatorId);

    long countByOperator_IdAndDeletedFalse(UUID operatorId);
}
