package com.explorenext.trip.ai.repository;

import com.explorenext.trip.ai.entity.AiRecommendationImpression;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

public interface AiRecommendationImpressionRepository extends JpaRepository<AiRecommendationImpression, UUID> {
    List<AiRecommendationImpression> findBySession_IdAndDeletedFalseOrderByScoreDesc(UUID sessionId);

    List<AiRecommendationImpression> findByPartnerIdAndDeletedFalseOrderByCreatedAtDesc(UUID partnerId);

    @Query("SELECT i FROM AiRecommendationImpression i WHERE i.partnerId = :partnerId AND i.booked = true AND i.deleted = false ORDER BY i.createdAt DESC")
    List<AiRecommendationImpression> findConversionsByPartnerId(UUID partnerId);

    long countByBookedTrueAndDeletedFalse();

    @Modifying
    @Transactional
    void deleteBySession_Id(UUID sessionId);
}
