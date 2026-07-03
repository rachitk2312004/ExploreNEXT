package com.explorenext.trip.ai.planner;

import com.explorenext.trip.ai.budget.AiBudgetEngine;
import com.explorenext.trip.ai.budget.BudgetBreakdown;
import com.explorenext.trip.ai.dto.response.PlannerSessionResponse;
import com.explorenext.trip.ai.entity.AiPlannerSession;
import com.explorenext.trip.ai.entity.AiPromptAnalytics;
import com.explorenext.trip.ai.entity.AiRecommendationImpression;
import com.explorenext.trip.ai.enums.AiEntityType;
import com.explorenext.trip.ai.enums.AiSessionStatus;
import com.explorenext.trip.ai.export.PlanExportService;
import com.explorenext.trip.ai.integration.BookingIntegrationClient;
import com.explorenext.trip.ai.integration.PlannerListingCard;
import com.explorenext.trip.ai.integration.PlannerSearchResult;
import com.explorenext.trip.ai.itinerary.AiItineraryEngine;
import com.explorenext.trip.ai.itinerary.ItineraryDayPlan;
import com.explorenext.trip.ai.memory.ConversationMemoryService;
import com.explorenext.trip.ai.ranking.RecommendationRanker;
import com.explorenext.trip.ai.repository.AiPlannerSessionRepository;
import com.explorenext.trip.ai.repository.AiPromptAnalyticsRepository;
import com.explorenext.trip.ai.repository.AiRecommendationImpressionRepository;
import com.explorenext.trip.ai.spi.AiProviderRegistry;
import com.explorenext.trip.dto.response.PageResponse;
import com.explorenext.trip.entity.Trip;
import com.explorenext.trip.entity.TripDestination;
import com.explorenext.trip.enums.BudgetType;
import com.explorenext.trip.enums.TripStatus;
import com.explorenext.trip.exception.TripException;
import com.explorenext.trip.repository.TripRepository;
import com.explorenext.trip.service.BudgetEngineService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class AiPlannerService {
    private final AiPlannerSessionRepository sessionRepository;
    private final AiRecommendationImpressionRepository impressionRepository;
    private final AiPromptAnalyticsRepository analyticsRepository;
    private final TravelIntentParser intentParser;
    private final BookingIntegrationClient bookingClient;
    private final AiBudgetEngine budgetEngine;
    private final AiItineraryEngine itineraryEngine;
    private final RecommendationRanker ranker;
    private final ConversationMemoryService memoryService;
    private final PlanExportService exportService;
    private final TripRepository tripRepository;
    private final BudgetEngineService budgetEngineService;
    private final AiProviderRegistry providerRegistry;
    private final ObjectMapper objectMapper;

    @Transactional
    public PlannerSessionResponse createSession(UUID userId, String prompt) {
        AiPlannerSession session = AiPlannerSession.builder()
                .userId(userId)
                .provider(providerRegistry.getDefault().providerType())
                .status(AiSessionStatus.ACTIVE)
                .rawPrompt(prompt)
                .shareToken(UUID.randomUUID().toString().replace("-", ""))
                .build();
        session = sessionRepository.save(session);
        memoryService.saveUserMessage(session, prompt);
        recordAnalytics(prompt, null, userId, false);
        return toResponse(session, null, null, null, null);
    }

    @Transactional
    public PlannerSessionResponse plan(UUID sessionId, UUID userId) {
        AiPlannerSession session = loadOwned(sessionId, userId);
        TravelIntent intent = intentParser.parse(session.getRawPrompt(), true);
        return executePlan(session, userId, intent);
    }

    @Transactional
    public PlannerSessionResponse replanWithIntent(UUID sessionId, UUID userId, TravelIntent intent) {
        AiPlannerSession session = loadOwned(sessionId, userId);
        session.setParsedIntentJson(intentParser.toJson(intent));
        return executePlan(session, userId, intent);
    }

    private PlannerSessionResponse executePlan(AiPlannerSession session, UUID userId, TravelIntent intent) {
        session.setParsedIntentJson(intentParser.toJson(intent));

        PlannerSearchResult searchResult = bookingClient.search(intent);
        Set<String> keywords = extractKeywords(session.getRawPrompt(), intent);
        List<PlannerListingCard> ranked = ranker.flattenAndRank(searchResult, session.getRawPrompt(), keywords);

        BudgetBreakdown budget = budgetEngine.build(intent);
        List<ItineraryDayPlan> itinerary = itineraryEngine.generate(intent, searchResult, ranked);

        Trip trip = createOrUpdateTrip(session, intent);
        session.setTrip(trip);
        saveImpressions(session, ranked);
        session.setStatus(AiSessionStatus.COMPLETED);

        String planJson = serializePlan(budget, itinerary, ranked);
        memoryService.saveAssistantMessage(session,
                "Your " + intent.durationDays() + "-day trip to " + intent.destination() + " is ready.",
                planJson);

        String html = exportService.renderHtml(intent, budget, itinerary, ranked);
        exportService.saveExportHtml(session, html);

        sessionRepository.save(session);
        recordAnalytics(session.getRawPrompt(), intent.destination(), userId, true);
        return toResponse(session, intent, budget, itinerary, ranked);
    }

    @Transactional(readOnly = true)
    public PlannerSessionResponse getSession(UUID sessionId, UUID userId) {
        AiPlannerSession session = loadOwned(sessionId, userId);
        PlanSnapshot snapshot = loadPlanSnapshot(session);
        TravelIntent intent = session.getParsedIntentJson() != null
                ? intentParser.fromJson(session.getParsedIntentJson()) : null;
        return toResponse(session, intent, snapshot.budget(), snapshot.itinerary(), snapshot.recommendations());
    }

    @Transactional(readOnly = true)
    public PageResponse<PlannerSessionResponse> listUserSessions(UUID userId, int page, int size) {
        var p = sessionRepository.findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, PageRequest.of(page, size));
        return PageResponse.from(p.map(s -> {
            PlanSnapshot snap = loadPlanSnapshot(s);
            TravelIntent intent = s.getParsedIntentJson() != null ? intentParser.fromJson(s.getParsedIntentJson()) : null;
            return toResponse(s, intent, snap.budget(), snap.itinerary(), snap.recommendations());
        }));
    }

    @Transactional
    public PlannerSessionResponse duplicateSession(UUID sessionId, UUID userId) {
        AiPlannerSession source = loadOwned(sessionId, userId);
        AiPlannerSession copy = AiPlannerSession.builder()
                .userId(userId)
                .provider(source.getProvider())
                .status(AiSessionStatus.ACTIVE)
                .rawPrompt(source.getRawPrompt())
                .parsedIntentJson(source.getParsedIntentJson())
                .shareToken(UUID.randomUUID().toString().replace("-", ""))
                .build();
        copy = sessionRepository.save(copy);
        memoryService.saveUserMessage(copy, source.getRawPrompt() != null ? source.getRawPrompt() : "");
        if (source.getParsedIntentJson() != null) {
            return plan(copy.getId(), userId);
        }
        return toResponse(copy, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public PlannerSessionResponse getByShareToken(String token) {
        AiPlannerSession session = sessionRepository.findByShareTokenAndDeletedFalse(token)
                .orElseThrow(() -> new TripException("Shared plan not found", HttpStatus.NOT_FOUND));
        PlanSnapshot snapshot = loadPlanSnapshot(session);
        TravelIntent intent = session.getParsedIntentJson() != null
                ? intentParser.fromJson(session.getParsedIntentJson()) : null;
        return toResponse(session, intent, snapshot.budget(), snapshot.itinerary(), snapshot.recommendations());
    }

    AiPlannerSession loadOwned(UUID sessionId, UUID userId) {
        return sessionRepository.findByIdAndUserIdAndDeletedFalse(sessionId, userId)
                .orElseThrow(() -> new TripException("Planner session not found", HttpStatus.NOT_FOUND));
    }

    private Trip createOrUpdateTrip(AiPlannerSession session, TravelIntent intent) {
        Trip trip = session.getTrip();
        if (trip == null) {
            trip = Trip.builder()
                    .ownerUserId(session.getUserId())
                    .title("AI Trip to " + intent.destination())
                    .status(TripStatus.PLANNED)
                    .destinationCity(intent.destination())
                    .destinationCountry("India")
                    .startDate(intent.startDate())
                    .endDate(intent.endDate())
                    .budgetAmount(intent.budget())
                    .budgetType(resolveBudgetType(intent.budget()))
                    .memberCount(intent.groupSize())
                    .preferenceSlugs(new HashSet<>(intent.activities()))
                    .build();
            TripDestination dest = TripDestination.builder()
                    .trip(trip)
                    .city(intent.destination())
                    .country("India")
                    .build();
            trip.setDestination(dest);
            trip = tripRepository.save(trip);
        } else {
            trip.setDestinationCity(intent.destination());
            trip.setStartDate(intent.startDate());
            trip.setEndDate(intent.endDate());
            trip.setBudgetAmount(intent.budget());
            trip.setMemberCount(intent.groupSize());
            trip.setPreferenceSlugs(new HashSet<>(intent.activities()));
            trip = tripRepository.save(trip);
        }
        budgetEngineService.calculateAndSave(trip);
        return trip;
    }

    private void saveImpressions(AiPlannerSession session, List<PlannerListingCard> ranked) {
        impressionRepository.deleteBySession_Id(session.getId());
        session.getImpressions().clear();
        int rank = 0;
        for (PlannerListingCard card : ranked) {
            if (card.getId() == null) {
                continue;
            }
            BigDecimal score = BigDecimal.valueOf(Math.max(0.1, 1.0 - rank * 0.05));
            AiRecommendationImpression imp = AiRecommendationImpression.builder()
                    .session(session)
                    .partnerId(card.getPartnerId())
                    .entityType(card.getEntityType() != null ? card.getEntityType() : AiEntityType.HOTEL)
                    .entityId(card.getId())
                    .score(score)
                    .build();
            session.getImpressions().add(imp);
            rank++;
        }
        impressionRepository.saveAll(session.getImpressions());
    }

    private static BudgetType resolveBudgetType(BigDecimal budget) {
        if (budget == null) {
            return BudgetType.MEDIUM;
        }
        if (budget.compareTo(new BigDecimal("15000")) < 0) {
            return BudgetType.LOW;
        }
        if (budget.compareTo(new BigDecimal("50000")) > 0) {
            return BudgetType.LUXURY;
        }
        return BudgetType.MEDIUM;
    }

    private Set<String> extractKeywords(String prompt, TravelIntent intent) {
        Set<String> keywords = new LinkedHashSet<>();
        if (prompt != null) {
            Stream.of(prompt.toLowerCase().split("\\W+"))
                    .filter(w -> w.length() > 3)
                    .forEach(keywords::add);
        }
        if (intent.activities() != null) {
            keywords.addAll(intent.activities());
        }
        if (intent.landmarks() != null) {
            keywords.addAll(intent.landmarks());
        }
        return keywords;
    }

    private void recordAnalytics(String prompt, String destination, UUID userId, boolean success) {
        analyticsRepository.save(AiPromptAnalytics.builder()
                .promptText(prompt)
                .destination(destination)
                .userId(userId)
                .success(success)
                .build());
    }

    private String serializePlan(BudgetBreakdown budget, List<ItineraryDayPlan> itinerary, List<PlannerListingCard> recs) {
        try {
            return objectMapper.writeValueAsString(new PlanSnapshot(budget, itinerary, recs));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize plan", e);
        }
    }

    private PlanSnapshot loadPlanSnapshot(AiPlannerSession session) {
        return memoryService.getMessages(session.getId()).stream()
                .filter(m -> m.getRole().name().equals("ASSISTANT") && m.getMetadataJson() != null)
                .reduce((a, b) -> b)
                .map(m -> {
                    try {
                        return objectMapper.readValue(m.getMetadataJson(), PlanSnapshot.class);
                    } catch (JsonProcessingException e) {
                        return new PlanSnapshot(null, null, null);
                    }
                })
                .orElse(new PlanSnapshot(null, null, null));
    }

    private static PlannerSessionResponse toResponse(
            AiPlannerSession session,
            TravelIntent intent,
            BudgetBreakdown budget,
            List<ItineraryDayPlan> itinerary,
            List<PlannerListingCard> recommendations) {
        return PlannerSessionResponse.builder()
                .id(session.getId())
                .tripId(session.getTrip() != null ? session.getTrip().getId() : null)
                .status(session.getStatus())
                .rawPrompt(session.getRawPrompt())
                .intent(intent)
                .budget(budget)
                .itinerary(itinerary)
                .recommendations(recommendations)
                .shareToken(session.getShareToken())
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .build();
    }

    record PlanSnapshot(BudgetBreakdown budget, List<ItineraryDayPlan> itinerary, List<PlannerListingCard> recommendations) {}
}
