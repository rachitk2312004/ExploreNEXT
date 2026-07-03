package com.explorenext.trip.ai.planner;

import com.explorenext.trip.ai.enums.AccommodationPreference;
import com.explorenext.trip.ai.prompts.PromptTemplates;
import com.explorenext.trip.ai.providers.MockAiProvider;
import com.explorenext.trip.ai.spi.AiCompletionRequest;
import com.explorenext.trip.ai.spi.AiProviderRegistry;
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

    private final MockAiProvider mockAiProvider;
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
        } catch (Exception e) {
            log.warn("AI intent enhancement failed, using rule-based parse: {}", e.getMessage());
            return ruleBased;
        }
    }

    TravelIntent parseWithRules(String rawPrompt) {
        String lower = rawPrompt.toLowerCase(Locale.ROOT);
        String destination = mockAiProvider.extractDestination(lower);
        BigDecimal budget = mockAiProvider.extractBudget(lower);
        int days = mockAiProvider.extractDays(lower);
        int groupSize = mockAiProvider.extractGroupSize(lower);
        AccommodationPreference accommodation = mockAiProvider.extractAccommodation(lower);
        Set<String> transport = mockAiProvider.extractTransport(lower);
        List<String> activities = mockAiProvider.extractActivities(lower);
        List<String> landmarks = mockAiProvider.extractLandmarks(lower, destination);

        LocalDate start = extractStartDate(rawPrompt).orElse(LocalDate.now().plusWeeks(2));
        LocalDate end = start.plusDays(Math.max(days, 1) - 1);

        return new TravelIntent(
                destination, budget, start, end, groupSize, Math.max(days, 1),
                accommodation, transport, activities, landmarks);
    }

    TravelIntent parseFromAiResponse(String response) throws JsonProcessingException {
        String json = extractJson(response);
        JsonNode node = objectMapper.readTree(json);
        String destination = textOr(node, "destination", "Manali");
        BigDecimal budget = node.has("budget") ? new BigDecimal(node.get("budget").asText()) : new BigDecimal("25000");
        LocalDate start = parseDate(node, "startDate", LocalDate.now().plusWeeks(2));
        LocalDate end = parseDate(node, "endDate", start.plusDays(2));
        int groupSize = node.path("groupSize").asInt(2);
        int durationDays = node.path("durationDays").asInt((int) java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1);
        AccommodationPreference accommodation = AccommodationPreference.valueOf(
                node.path("accommodationPreference").asText("ANY"));
        Set<String> transport = new LinkedHashSet<>();
        node.path("transportPreferences").forEach(n -> transport.add(n.asText()));
        List<String> activities = new ArrayList<>();
        node.path("activities").forEach(n -> activities.add(n.asText()));
        List<String> landmarks = new ArrayList<>();
        node.path("landmarks").forEach(n -> landmarks.add(n.asText()));
        return new TravelIntent(destination, budget, start, end, groupSize, durationDays, accommodation, transport, activities, landmarks);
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
