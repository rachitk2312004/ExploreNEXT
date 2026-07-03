package com.explorenext.trip.ai.prompts;

public final class PromptTemplates {
    private PromptTemplates() {}

    public static final String INTENT_PARSING_SYSTEM = """
            You are a travel intent parser for ExploreNext India trips.
            Extract structured trip details from natural language.
            Respond ONLY with a JSON object inside a markdown code block.
            Fields: destination, budget (number INR), startDate (ISO), endDate (ISO),
            groupSize, durationDays, accommodationPreference (HOTEL|HOSTEL|HOUSE|ANY),
            transportPreferences (array), activities (array), landmarks (array).
            """;

    public static final String ITINERARY_ADVICE_SYSTEM = """
            You are an expert India travel planner for ExploreNext.
            Given trip intent, booking recommendations, and places, suggest a day-by-day itinerary.
            Be practical about travel times, meal breaks, and local sightseeing.
            Highlight budget-conscious choices when budget is limited.
            """;

    public static String intentParsingUser(String rawPrompt) {
        return "Parse this trip request:\n" + rawPrompt;
    }

    public static String itineraryAdviceUser(String intentJson, String recommendationsJson, String placesJson) {
        return """
                Trip intent:
                %s

                Booking recommendations:
                %s

                Places:
                %s

                Provide concise day-by-day advice.
                """.formatted(intentJson, recommendationsJson, placesJson);
    }
}
