package com.explorenext.booking.ai.service;

import com.explorenext.booking.ai.aggregator.PlannerSearchAggregator;
import com.explorenext.booking.ai.dto.PlannerSearchRequest;
import com.explorenext.booking.ai.dto.PlannerSearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiRecommendationService {

    private final PlannerSearchAggregator plannerSearchAggregator;

    public PlannerSearchResponse search(PlannerSearchRequest request) {
        return plannerSearchAggregator.aggregate(request);
    }
}
