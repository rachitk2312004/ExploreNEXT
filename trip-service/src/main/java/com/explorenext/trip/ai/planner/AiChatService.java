package com.explorenext.trip.ai.planner;

import com.explorenext.trip.ai.dto.response.PlannerChatResponse;
import com.explorenext.trip.ai.dto.response.PlannerSessionResponse;
import com.explorenext.trip.ai.entity.AiPlannerSession;
import com.explorenext.trip.ai.enums.AccommodationPreference;
import com.explorenext.trip.ai.memory.ConversationMemoryService;
import com.explorenext.trip.ai.repository.AiPlannerSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AiChatService {
    private static final Pattern BUDGET_CHANGE = Pattern.compile(
            "(?:change|update|set|increase|decrease)\\s+(?:budget|budget to|budget)\\s*(?:to|as)?\\s*([\\d,]+(?:k|K|lakh)?)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DESTINATION_CHANGE = Pattern.compile(
            "(?:change|switch|go to|visit)\\s+(?:destination to|to)?\\s*([A-Za-z][A-Za-z\\s]{2,25})",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern HOTEL_SWAP = Pattern.compile(
            "(?:swap|change|switch)\\s+(?:hotel|stay|accommodation)", Pattern.CASE_INSENSITIVE);

    private final AiPlannerService plannerService;
    private final TravelIntentParser intentParser;
    private final ConversationMemoryService memoryService;
    private final AiPlannerSessionRepository sessionRepository;

    @Transactional
    public PlannerChatResponse chat(UUID sessionId, UUID userId, String message) {
        AiPlannerSession session = plannerService.loadOwned(sessionId, userId);
        memoryService.saveUserMessage(session, message);

        Modification mod = detectModification(message, session);
        String reply;
        PlannerSessionResponse updated;

        if (mod.requiresReplan()) {
            session.setRawPrompt(mergePrompt(session.getRawPrompt(), message, mod));
            session.setParsedIntentJson(intentParser.toJson(mod.intent()));
            sessionRepository.save(session);
            updated = plannerService.replanWithIntent(sessionId, userId, mod.intent());
            reply = buildReply(mod);
        } else {
            reply = "Got it! Your current plan for "
                    + (session.getParsedIntentJson() != null
                    ? intentParser.fromJson(session.getParsedIntentJson()).destination()
                    : "your trip")
                    + " is unchanged. Ask me to change budget, destination, or hotel to adjust the plan.";
            updated = plannerService.getSession(sessionId, userId);
        }

        memoryService.saveAssistantMessage(session, reply, null);
        return PlannerChatResponse.builder().reply(reply).session(updated).build();
    }

    private Modification detectModification(String message, AiPlannerSession session) {
        String lower = message.toLowerCase(Locale.ROOT);
        TravelIntent current = session.getParsedIntentJson() != null
                ? intentParser.fromJson(session.getParsedIntentJson())
                : intentParser.parse(session.getRawPrompt());

        Matcher budgetMatcher = BUDGET_CHANGE.matcher(message);
        if (budgetMatcher.find()) {
            BigDecimal newBudget = parseAmount(budgetMatcher.group(1));
            TravelIntent updated = new TravelIntent(
                    current.destination(), newBudget, current.startDate(), current.endDate(),
                    current.groupSize(), current.durationDays(), current.accommodationPreference(),
                    current.transportPreferences(), current.activities(), current.landmarks());
            return new Modification(updated, ModificationType.BUDGET);
        }

        Matcher destMatcher = DESTINATION_CHANGE.matcher(message);
        if (destMatcher.find()) {
            String dest = destMatcher.group(1).trim();
            TravelIntent updated = new TravelIntent(
                    dest, current.budget(), current.startDate(), current.endDate(),
                    current.groupSize(), current.durationDays(), current.accommodationPreference(),
                    current.transportPreferences(), current.activities(), current.landmarks());
            return new Modification(updated, ModificationType.DESTINATION);
        }

        if (HOTEL_SWAP.matcher(lower).find()) {
            AccommodationPreference pref = lower.contains("hostel") ? AccommodationPreference.HOSTEL
                    : lower.contains("homestay") || lower.contains("house") ? AccommodationPreference.HOUSE
                    : AccommodationPreference.HOTEL;
            TravelIntent updated = new TravelIntent(
                    current.destination(), current.budget(), current.startDate(), current.endDate(),
                    current.groupSize(), current.durationDays(), pref,
                    current.transportPreferences(), current.activities(), current.landmarks());
            return new Modification(updated, ModificationType.ACCOMMODATION);
        }

        return new Modification(current, ModificationType.NONE);
    }

    private static BigDecimal parseAmount(String raw) {
        String cleaned = raw.replace(",", "").toLowerCase(Locale.ROOT);
        BigDecimal amount = new BigDecimal(cleaned.replaceAll("[^\\d.]", ""));
        if (cleaned.contains("lakh")) {
            amount = amount.multiply(new BigDecimal("100000"));
        } else if (cleaned.contains("k")) {
            amount = amount.multiply(new BigDecimal("1000"));
        }
        return amount;
    }

    private static String mergePrompt(String existing, String message, Modification mod) {
        return (existing != null ? existing : "") + "\n[Update] " + message
                + " -> " + mod.type().name();
    }

    private static String buildReply(Modification mod) {
        return switch (mod.type()) {
            case BUDGET -> "Updated your budget to ₹" + mod.intent().budget() + " and refreshed the plan.";
            case DESTINATION -> "Switched destination to " + mod.intent().destination() + " and rebuilt your itinerary.";
            case ACCOMMODATION -> "Updated accommodation preference to "
                    + mod.intent().accommodationPreference().name().toLowerCase(Locale.ROOT)
                    + " and refreshed recommendations.";
            case NONE -> "Plan updated.";
        };
    }

    enum ModificationType { NONE, BUDGET, DESTINATION, ACCOMMODATION }

    record Modification(TravelIntent intent, ModificationType type) {
        boolean requiresReplan() {
            return type != ModificationType.NONE;
        }
    }
}
