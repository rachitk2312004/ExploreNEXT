package com.explorenext.booking.repository;

import com.explorenext.booking.entity.BusRoute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BusRouteRepository extends JpaRepository<BusRoute, UUID> {
    List<BusRoute> findByOperator_IdAndDeletedFalseOrderByCreatedAtDesc(UUID operatorId);

    Optional<BusRoute> findByIdAndOperator_IdAndDeletedFalse(UUID id, UUID operatorId);

    long countByOperator_IdAndDeletedFalse(UUID operatorId);
}
