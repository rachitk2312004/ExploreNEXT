package com.explorenext.trip.ai.dto.response;

import com.explorenext.trip.ai.budget.BudgetBreakdown;
import com.explorenext.trip.ai.enums.AiSessionStatus;
import com.explorenext.trip.ai.itinerary.ItineraryDayPlan;
import com.explorenext.trip.ai.integration.PlannerListingCard;
import com.explorenext.trip.ai.planner.TravelIntent;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class PlannerSessionResponse {
    private UUID id;
    private UUID tripId;
    private AiSessionStatus status;
    private String rawPrompt;
    private TravelIntent intent;
    private BudgetBreakdown budget;
    private List<ItineraryDayPlan> itinerary;
    private List<PlannerListingCard> recommendations;
    private String shareToken;
    private Instant createdAt;
    private Instant updatedAt;
}
