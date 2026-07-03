package com.explorenext.trip.ai.service;

import com.explorenext.trip.ai.dto.response.AiAnalyticsResponse;
import com.explorenext.trip.ai.enums.AiSessionStatus;
import com.explorenext.trip.ai.repository.AiPlannerSessionRepository;
import com.explorenext.trip.ai.repository.AiPromptAnalyticsRepository;
import com.explorenext.trip.ai.repository.AiRecommendationImpressionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminAiService {
    private final AiPromptAnalyticsRepository analyticsRepository;
    private final AiPlannerSessionRepository sessionRepository;
    private final AiRecommendationImpressionRepository impressionRepository;

    @Transactional(readOnly = true)
    public AiAnalyticsResponse getAnalytics() {
        List<AiAnalyticsResponse.DestinationCount> destinations = analyticsRepository.findPopularDestinations()
                .stream()
                .limit(20)
                .map(row -> AiAnalyticsResponse.DestinationCount.builder()
                        .destination(row[0] != null ? row[0].toString() : "Unknown")
                        .count(row[1] instanceof Number n ? n.longValue() : 0L)
                        .build())
                .toList();

        List<AiAnalyticsResponse.PromptCount> prompts = analyticsRepository.findPopularPrompts()
                .stream()
                .limit(20)
                .map(row -> AiAnalyticsResponse.PromptCount.builder()
                        .prompt(row[0] != null ? row[0].toString() : "")
                        .count(row[1] instanceof Number n ? n.longValue() : 0L)
                        .build())
                .toList();

        long totalSessions = sessionRepository.count();
        long successful = sessionRepository.countByStatusAndDeletedFalse(AiSessionStatus.COMPLETED);
        long impressions = impressionRepository.count();
        long conversions = impressionRepository.countByBookedTrueAndDeletedFalse();

        return AiAnalyticsResponse.builder()
                .totalSessions(totalSessions)
                .successfulPlans(successful)
                .recommendationImpressions(impressions)
                .bookingConversions(conversions)
                .popularDestinations(destinations)
                .popularPrompts(prompts)
                .build();
    }
}
