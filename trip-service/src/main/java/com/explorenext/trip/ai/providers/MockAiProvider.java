package com.explorenext.trip.ai.providers;

import com.explorenext.trip.ai.enums.AiProviderType;
import com.explorenext.trip.ai.planner.RuleBasedIntentExtractor;
import com.explorenext.trip.ai.spi.AiCompletionRequest;
import com.explorenext.trip.ai.spi.AiProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Local/test-only AI stub. Never loaded under the {@code prod} profile.
 */
@Component
@Profile("!prod")
@RequiredArgsConstructor
public class MockAiProvider implements AiProvider {
    private final RuleBasedIntentExtractor extractor;

    @Override
    public AiProviderType providerType() {
        return AiProviderType.MOCK;
    }

    @Override
    public String complete(AiCompletionRequest request) {
        String prompt = request.userPrompt() != null ? request.userPrompt().toLowerCase(Locale.ROOT) : "";
        String destination = extractor.extractDestination(prompt);
        BigDecimal budget = extractor.extractBudget(prompt);
        int days = extractor.extractDays(prompt);
        int groupSize = extractor.extractGroupSize(prompt);
        var accommodation = extractor.extractAccommodation(prompt);
        Set<String> transport = extractor.extractTransport(prompt);
        List<String> activities = extractor.extractActivities(prompt);
        List<String> landmarks = extractor.extractLandmarks(prompt, destination);

        LocalDate start = LocalDate.now().plusWeeks(2);
        LocalDate end = start.plusDays(Math.max(days, 1) - 1);

        String json = """
                ```json
                {
                  "destination": "%s",
                  "budget": %s,
                  "startDate": "%s",
                  "endDate": "%s",
                  "groupSize": %d,
                  "durationDays": %d,
                  "accommodationPreference": "%s",
                  "transportPreferences": %s,
                  "activities": %s,
                  "landmarks": %s
                }
                ```
                """.formatted(
                destination,
                budget,
                start,
                end,
                groupSize,
                Math.max(days, 1),
                accommodation.name(),
                toJsonArray(transport),
                toJsonStringArray(activities),
                toJsonStringArray(landmarks));

        if (request.systemPrompt() != null && request.systemPrompt().contains("itinerary")) {
            return """
                    Day 1: Arrive in %s, check in, explore local market and sunset point.
                    Day 2: Sightseeing at key landmarks including %s.
                    Day 3: Adventure activities and relaxed evening.
                    Budget tip: allocate ~40%% to stay, 25%% to transport.
                    """.formatted(destination, landmarks.isEmpty() ? "city center" : landmarks.get(0));
        }
        return json;
    }

    private static String toJsonArray(Set<String> values) {
        return values.stream().map(v -> "\"" + v + "\"").reduce((a, b) -> a + ", " + b)
                .map(s -> "[" + s + "]").orElse("[]");
    }

    private static String toJsonStringArray(List<String> values) {
        return values.stream().map(v -> "\"" + v + "\"").reduce((a, b) -> a + ", " + b)
                .map(s -> "[" + s + "]").orElse("[]");
    }
}
