package com.explorenext.trip.ai.itinerary;

import com.explorenext.trip.ai.enums.ItineraryActivityType;

import java.time.LocalTime;

public record ItineraryActivity(
        ItineraryActivityType type,
        LocalTime time,
        String title,
        String description,
        String bookingLink
) {}
