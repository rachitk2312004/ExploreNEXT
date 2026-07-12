package com.explorenext.trip.ai.planner;

import com.explorenext.trip.ai.enums.AccommodationPreference;
import com.explorenext.trip.ai.prompts.PromptTemplates;
import com.explorenext.trip.ai.spi.AiCompletionRequest;
import com.explorenext.trip.ai.spi.AiProviderRegistry;
import com.explorenext.trip.exception.TripException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class TravelIntentParser {
    private static final Pattern JSON_BLOCK = Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);

    private final RuleBasedIntentExtractor ruleBasedIntentExtractor;
    private final AiProviderRegistry providerRegistry;
    private final ObjectMapper objectMapper;

    public TravelIntent parse(String rawPrompt) {
        return parse(rawPrompt, false);
    }

    public TravelIntent parse(String rawPrompt, boolean useAiEnhancement) {
        TravelIntent ruleBased = parseWithRules(rawPrompt);
        if (!useAiEnhancement) {
            return ruleBased;
        }
        try {
            var provider = providerRegistry.getDefault();
            String response = provider.complete(new AiCompletionRequest(
                    PromptTemplates.INTENT_PARSING_SYSTEM,
                    PromptTemplates.intentParsingUser(rawPrompt),
                    1024));
            TravelIntent enhanced = parseFromAiResponse(response);
            return merge(ruleBased, enhanced);
        } catch (TripException e) {
            throw e;
        } catch (Exception e) {
            log.warn("AI intent enhancement produced an invalid response: {}", e.getMessage());
            throw new TripException(
                    "AI provider returned an invalid response",
                    org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "AI_INVALID_RESPONSE");
        }
    }

    TravelIntent parseWithRules(String rawPrompt) {
        String lower = rawPrompt.toLowerCase(Locale.ROOT);
        String destination = ruleBasedIntentExtractor.extractDestination(lower);
        BigDecimal budget = ruleBasedIntentExtractor.extractBudget(lower);
        int days = ruleBasedIntentExtractor.extractDays(lower);
        int groupSize = ruleBasedIntentExtractor.extractGroupSize(lower);
        AccommodationPreference accommodation = ruleBasedIntentExtractor.extractAccommodation(lower);
        Set<String> transport = ruleBasedIntentExtractor.extractTransport(lower);
        List<String> activities = ruleBasedIntentExtractor.extractActivities(lower);
        List<String> landmarks = ruleBasedIntentExtractor.extractLandmarks(lower, destination);

        LocalDate start = extractStartDate(rawPrompt).orElse(LocalDate.now().plusWeeks(2));
        LocalDate end = start.plusDays(Math.max(days, 1) - 1);

        return new TravelIntent(
                destination, budget, start, end, groupSize, Math.max(days, 1),
                accommodation, transport, activities, landmarks);
    }

    TravelIntent parseFromAiResponse(String response) throws JsonProcessingException {
        String json = extractJson(response);
        JsonNode node = objectMapper.readTree(json);
        if (!node.isObject()) {
            throw new IllegalArgumentException("AI response JSON is not an object");
        }
        String destination = textOr(node, "destination", null);
        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException("AI response missing destination");
        }
        BigDecimal budget = node.has("budget") && !node.get("budget").isNull()
                ? new BigDecimal(node.get("budget").asText())
                : null;
        LocalDate start = parseDate(node, "startDate", null);
        LocalDate end = parseDate(node, "endDate", start != null ? start.plusDays(2) : null);
        int groupSize = node.path("groupSize").asInt(0);
        int durationDays = node.path("durationDays").asInt(0);
        AccommodationPreference accommodation = AccommodationPreference.ANY;
        if (node.hasNonNull("accommodationPreference")) {
            accommodation = AccommodationPreference.valueOf(node.get("accommodationPreference").asText("ANY"));
        }
        Set<String> transport = new LinkedHashSet<>();
        node.path("transportPreferences").forEach(n -> transport.add(n.asText()));
        List<String> activities = new ArrayList<>();
        node.path("activities").forEach(n -> activities.add(n.asText()));
        List<String> landmarks = new ArrayList<>();
        node.path("landmarks").forEach(n -> landmarks.add(n.asText()));
        if (durationDays <= 0 && start != null && end != null) {
            durationDays = (int) java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
        }
        return new TravelIntent(
                destination,
                budget,
                start,
                end,
                groupSize,
                durationDays,
                accommodation,
                transport,
                activities,
                landmarks);
    }

    public String toJson(TravelIntent intent) {
        try {
            return objectMapper.writeValueAsString(intent);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize travel intent", e);
        }
    }

    public TravelIntent fromJson(String json) {
        try {
            return objectMapper.readValue(json, TravelIntent.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize travel intent", e);
        }
    }

    private static TravelIntent merge(TravelIntent base, TravelIntent enhanced) {
        return new TravelIntent(
                enhanced.destination() != null ? enhanced.destination() : base.destination(),
                enhanced.budget() != null ? enhanced.budget() : base.budget(),
                enhanced.startDate() != null ? enhanced.startDate() : base.startDate(),
                enhanced.endDate() != null ? enhanced.endDate() : base.endDate(),
                enhanced.groupSize() > 0 ? enhanced.groupSize() : base.groupSize(),
                enhanced.durationDays() > 0 ? enhanced.durationDays() : base.durationDays(),
                enhanced.accommodationPreference() != null ? enhanced.accommodationPreference() : base.accommodationPreference(),
                enhanced.transportPreferences().isEmpty() ? base.transportPreferences() : enhanced.transportPreferences(),
                enhanced.activities().isEmpty() ? base.activities() : enhanced.activities(),
                enhanced.landmarks().isEmpty() ? base.landmarks() : enhanced.landmarks());
    }

    private static String extractJson(String response) {
        Matcher m = JSON_BLOCK.matcher(response);
        if (m.find()) {
            return m.group(1).trim();
        }
        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return response.substring(start, end + 1);
        }
        return response;
    }

    private static java.util.Optional<LocalDate> extractStartDate(String prompt) {
        Pattern iso = Pattern.compile("(\\d{4}-\\d{2}-\\d{2})");
        Matcher m = iso.matcher(prompt);
        if (m.find()) {
            try {
                return java.util.Optional.of(LocalDate.parse(m.group(1)));
            } catch (DateTimeParseException ignored) {
                return java.util.Optional.empty();
            }
        }
        return java.util.Optional.empty();
    }

    private static LocalDate parseDate(JsonNode node, String field, LocalDate fallback) {
        if (!node.has(field) || node.get(field).isNull()) {
            return fallback;
        }
        try {
            return LocalDate.parse(node.get(field).asText());
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }

    private static String textOr(JsonNode node, String field, String fallback) {
        return node.has(field) && !node.get(field).isNull() ? node.get(field).asText() : fallback;
    }
}
