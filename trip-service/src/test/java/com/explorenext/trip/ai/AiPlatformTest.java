package com.explorenext.trip.ai;

import com.explorenext.trip.ai.budget.AiBudgetEngine;
import com.explorenext.trip.ai.enums.AccommodationPreference;
import com.explorenext.trip.ai.integration.PlannerListingCard;
import com.explorenext.trip.ai.planner.RuleBasedIntentExtractor;
import com.explorenext.trip.ai.planner.TravelIntent;
import com.explorenext.trip.ai.planner.TravelIntentParser;
import com.explorenext.trip.ai.ranking.RecommendationRanker;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AiPlatformTest {

    private final RuleBasedIntentExtractor extractor = new RuleBasedIntentExtractor();
    private final TravelIntentParser parser = new TravelIntentParser(extractor, null, new ObjectMapper());
    private final AiBudgetEngine budgetEngine = new AiBudgetEngine();
    private final RecommendationRanker ranker = new RecommendationRanker();

    @Test
    void intentParser_extractsManaliTrip() {
        String prompt = "I want a 5-day trip to Manali for under ₹25,000 with a bike rental and a hotel near Mall Road.";
        var intent = parser.parse(prompt);
        assertEquals("Manali", intent.destination());
        assertTrue(intent.budget().compareTo(BigDecimal.valueOf(20000)) >= 0);
        assertEquals(5, intent.durationDays());
        assertTrue(intent.transportPreferences().stream().anyMatch(t -> t.toLowerCase().contains("bike")));
    }

    @Test
    void budgetEngine_splitsBudget() {
        TravelIntent intent = new TravelIntent(
                "Manali", BigDecimal.valueOf(25000), LocalDate.now(), LocalDate.now().plusDays(4),
                2, 5, AccommodationPreference.HOTEL, Set.of("BIKE"), List.of(), List.of());
        var breakdown = budgetEngine.build(intent);
        assertEquals(0, breakdown.totalBudget().compareTo(BigDecimal.valueOf(25000)));
        assertTrue(breakdown.accommodation().compareTo(BigDecimal.ZERO) > 0);
        BigDecimal sum = breakdown.accommodation()
                .add(breakdown.transport())
                .add(breakdown.activities())
                .add(breakdown.food())
                .add(breakdown.taxesAndFees());
        assertEquals(0, sum.compareTo(breakdown.totalBudget()));
    }

    @Test
    void intentParser_extractsGoaDestination() {
        var intent = parser.parse("weekend trip to goa with 3 friends");
        assertEquals("Goa", intent.destination());
        assertTrue(intent.groupSize() >= 1);
    }

    @Test
    void recommendationRanker_boostsKeywordMatch() {
        PlannerListingCard mallHotel = new PlannerListingCard();
        mallHotel.setTitle("Mall Road Hotel");
        mallHotel.setCity("Manali");
        mallHotel.setRating(4.2);

        PlannerListingCard other = new PlannerListingCard();
        other.setTitle("Downtown Resort");
        other.setCity("Manali");
        other.setRating(4.2);

        var ranked = ranker.rank(List.of(other, mallHotel), "hotel near mall road manali", Set.of("mall", "hotel"));
        assertEquals("Mall Road Hotel", ranked.get(0).getTitle());
    }
}
