package com.explorenext.trip.ai.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AiAnalyticsResponse {
    private long totalSessions;
    private long successfulPlans;
    private long recommendationImpressions;
    private long bookingConversions;
    private List<DestinationCount> popularDestinations;
    private List<PromptCount> popularPrompts;

    @Data
    @Builder
    public static class DestinationCount {
        private String destination;
        private long count;
    }

    @Data
    @Builder
    public static class PromptCount {
        private String prompt;
        private long count;
    }
}
