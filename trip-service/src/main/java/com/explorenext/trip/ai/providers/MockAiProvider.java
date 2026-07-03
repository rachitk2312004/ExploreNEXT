package com.explorenext.trip.ai.providers;

import com.explorenext.trip.ai.enums.AccommodationPreference;
import com.explorenext.trip.ai.enums.AiProviderType;
import com.explorenext.trip.ai.spi.AiCompletionRequest;
import com.explorenext.trip.ai.spi.AiProvider;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MockAiProvider implements AiProvider {
    private static final Pattern BUDGET_PATTERN = Pattern.compile(
            "(?:budget|under|upto|up to|rs\\.?|inr|₹)\\s*([\\d,]+(?:\\.\\d+)?)\\s*(?:k|K|lakh|lakhs|L)?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DAYS_PATTERN = Pattern.compile(
            "(\\d+)\\s*[-]?(?:days?|nights?)", Pattern.CASE_INSENSITIVE);
    private static final Pattern GROUP_PATTERN = Pattern.compile(
            "(\\d+)\\s*(?:people|persons|travelers|travellers|friends|family)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DATE_RANGE = Pattern.compile(
            "(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4})\\s*(?:to|-)\\s*(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4})");

    private static final List<String> KNOWN_DESTINATIONS = List.of(
            "Manali", "Shimla", "Goa", "Jaipur", "Udaipur", "Rishikesh", "Mussoorie",
            "Darjeeling", "Ooty", "Munnar", "Leh", "Ladakh", "Kerala", "Delhi", "Mumbai");

    @Override
    public AiProviderType providerType() {
        return AiProviderType.MOCK;
    }

    @Override
    public String complete(AiCompletionRequest request) {
        String prompt = request.userPrompt() != null ? request.userPrompt().toLowerCase(Locale.ROOT) : "";
        String destination = extractDestination(prompt);
        BigDecimal budget = extractBudget(prompt);
        int days = extractDays(prompt);
        int groupSize = extractGroupSize(prompt);
        AccommodationPreference accommodation = extractAccommodation(prompt);
        Set<String> transport = extractTransport(prompt);
        List<String> activities = extractActivities(prompt);
        List<String> landmarks = extractLandmarks(prompt, destination);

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

    public String extractDestination(String prompt) {
        for (String city : KNOWN_DESTINATIONS) {
            if (prompt.contains(city.toLowerCase(Locale.ROOT))) {
                return city;
            }
        }
        Matcher toMatcher = Pattern.compile("(?:to|in|visit)\\s+([A-Za-z][A-Za-z\\s]{2,20})").matcher(prompt);
        if (toMatcher.find()) {
            return capitalize(toMatcher.group(1).trim());
        }
        return "Manali";
    }

    public BigDecimal extractBudget(String prompt) {
        Matcher m = BUDGET_PATTERN.matcher(prompt);
        if (m.find()) {
            String raw = m.group(1).replace(",", "");
            BigDecimal amount = new BigDecimal(raw);
            String tail = prompt.substring(m.end()).toLowerCase(Locale.ROOT);
            String full = m.group(0).toLowerCase(Locale.ROOT);
            if (full.contains("lakh") || tail.startsWith("lakh")) {
                amount = amount.multiply(new BigDecimal("100000"));
            } else if (full.contains("k") || tail.startsWith("k")) {
                amount = amount.multiply(new BigDecimal("1000"));
            }
            return amount;
        }
        return new BigDecimal("25000");
    }

    public int extractDays(String prompt) {
        Matcher m = DAYS_PATTERN.matcher(prompt);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return 3;
    }

    public int extractGroupSize(String prompt) {
        Matcher m = GROUP_PATTERN.matcher(prompt);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        if (prompt.contains("couple") || prompt.contains("two of us")) {
            return 2;
        }
        if (prompt.contains("solo") || prompt.contains("alone")) {
            return 1;
        }
        return 2;
    }

    public AccommodationPreference extractAccommodation(String prompt) {
        if (prompt.contains("hostel")) {
            return AccommodationPreference.HOSTEL;
        }
        if (prompt.contains("homestay") || prompt.contains("house") || prompt.contains("airbnb")) {
            return AccommodationPreference.HOUSE;
        }
        if (prompt.contains("hotel")) {
            return AccommodationPreference.HOTEL;
        }
        return AccommodationPreference.ANY;
    }

    public Set<String> extractTransport(String prompt) {
        Set<String> prefs = new LinkedHashSet<>();
        if (prompt.contains("bus")) {
            prefs.add("BUS");
        }
        if (prompt.contains("train")) {
            prefs.add("TRAIN");
        }
        if (prompt.contains("flight") || prompt.contains("fly")) {
            prefs.add("FLIGHT");
        }
        if (prompt.contains("cab") || prompt.contains("taxi") || prompt.contains("car")) {
            prefs.add("TAXI");
        }
        if (prompt.contains("bike")) {
            prefs.add("BIKE");
        }
        if (prefs.isEmpty()) {
            prefs.add("BUS");
        }
        return prefs;
    }

    public List<String> extractActivities(String prompt) {
        List<String> acts = new ArrayList<>();
        if (prompt.contains("trek") || prompt.contains("hiking")) {
            acts.add("trekking");
        }
        if (prompt.contains("paraglid")) {
            acts.add("paragliding");
        }
        if (prompt.contains("beach") || prompt.contains("swim")) {
            acts.add("beach");
        }
        if (prompt.contains("temple") || prompt.contains("heritage")) {
            acts.add("heritage");
        }
        if (prompt.contains("food") || prompt.contains("cuisine")) {
            acts.add("food");
        }
        if (acts.isEmpty()) {
            acts.add("sightseeing");
        }
        return acts;
    }

    public List<String> extractLandmarks(String prompt, String destination) {
        List<String> landmarks = new ArrayList<>();
        if (prompt.contains("mall road")) {
            landmarks.add("Mall Road");
        }
        if (prompt.contains("hadimba")) {
            landmarks.add("Hadimba Temple");
        }
        if (prompt.contains("rohtang")) {
            landmarks.add("Rohtang Pass");
        }
        if (landmarks.isEmpty() && "Manali".equalsIgnoreCase(destination)) {
            landmarks.add("Mall Road");
        }
        return landmarks;
    }

    private static String toJsonArray(Set<String> values) {
        return values.stream().map(v -> "\"" + v + "\"").reduce((a, b) -> a + ", " + b)
                .map(s -> "[" + s + "]").orElse("[]");
    }

    private static String toJsonStringArray(List<String> values) {
        return values.stream().map(v -> "\"" + v + "\"").reduce((a, b) -> a + ", " + b)
                .map(s -> "[" + s + "]").orElse("[]");
    }

    private static String capitalize(String s) {
        if (s == null || s.isBlank()) {
            return s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
