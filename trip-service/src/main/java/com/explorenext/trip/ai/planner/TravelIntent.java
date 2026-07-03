package com.explorenext.trip.ai.planner;

import com.explorenext.trip.ai.enums.AccommodationPreference;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public record TravelIntent(
        String destination,
        BigDecimal budget,
        LocalDate startDate,
        LocalDate endDate,
        int groupSize,
        int durationDays,
        AccommodationPreference accommodationPreference,
        Set<String> transportPreferences,
        List<String> activities,
        List<String> landmarks
) {}
