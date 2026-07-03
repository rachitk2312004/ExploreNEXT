package com.explorenext.trip.ai.repository;

import com.explorenext.trip.ai.entity.AiPromptAnalytics;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface AiPromptAnalyticsRepository extends JpaRepository<AiPromptAnalytics, UUID> {
    @Query("""
            SELECT a.destination, COUNT(a) FROM AiPromptAnalytics a
            WHERE a.deleted = false AND a.destination IS NOT NULL
            GROUP BY a.destination ORDER BY COUNT(a) DESC
            """)
    List<Object[]> findPopularDestinations();

    @Query("""
            SELECT a.promptText, COUNT(a) FROM AiPromptAnalytics a
            WHERE a.deleted = false AND a.promptText IS NOT NULL
            GROUP BY a.promptText ORDER BY COUNT(a) DESC
            """)
    List<Object[]> findPopularPrompts();

    List<AiPromptAnalytics> findTop20ByDeletedFalseOrderByCreatedAtDesc();
}
