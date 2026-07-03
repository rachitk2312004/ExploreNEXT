package com.explorenext.trip.ai.repository;

import com.explorenext.trip.ai.entity.AiPlannerSession;
import com.explorenext.trip.ai.enums.AiSessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AiPlannerSessionRepository extends JpaRepository<AiPlannerSession, UUID> {
    Optional<AiPlannerSession> findByIdAndUserIdAndDeletedFalse(UUID id, UUID userId);

    Page<AiPlannerSession> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Optional<AiPlannerSession> findByShareTokenAndDeletedFalse(String shareToken);

    long countByStatusAndDeletedFalse(AiSessionStatus status);
}
