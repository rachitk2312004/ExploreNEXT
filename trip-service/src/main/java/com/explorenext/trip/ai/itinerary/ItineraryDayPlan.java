package com.explorenext.trip.ai.itinerary;

import java.time.LocalDate;
import java.util.List;

public record ItineraryDayPlan(
        int dayNumber,
        LocalDate date,
        String title,
        List<ItineraryActivity> activities
) {}
