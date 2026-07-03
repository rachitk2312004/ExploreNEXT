package com.explorenext.trip.ai.repository;

import com.explorenext.trip.ai.entity.AiPlannerMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AiPlannerMessageRepository extends JpaRepository<AiPlannerMessage, UUID> {
    List<AiPlannerMessage> findBySession_IdAndDeletedFalseOrderByCreatedAtAsc(UUID sessionId);
}
