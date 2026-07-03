package com.explorenext.trip.ai.itinerary;

import com.explorenext.trip.ai.enums.ItineraryActivityType;
import com.explorenext.trip.ai.integration.PlannerListingCard;
import com.explorenext.trip.ai.integration.PlannerSearchResult;
import com.explorenext.trip.ai.planner.TravelIntent;
import com.explorenext.trip.integration.PlaceCardDto;
import com.explorenext.trip.integration.PlaceIntegrationClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class AiItineraryEngine {
    private final PlaceIntegrationClient placeClient;

    public List<ItineraryDayPlan> generate(
            TravelIntent intent,
            PlannerSearchResult recommendations,
            List<PlannerListingCard> rankedCards) {
        List<PlaceCardDto> places = placeClient.searchPlaces(
                intent.destination(),
                Set.copyOf(intent.activities()),
                null, null, 25.0,
                intent.durationDays() * 3 + 2);

        List<ItineraryDayPlan> days = new ArrayList<>();
        PlannerListingCard topStay = first(recommendations != null ? recommendations.getAccommodations() : null);
        int placeIdx = 0;

        for (int d = 1; d <= intent.durationDays(); d++) {
            LocalDate date = intent.startDate().plusDays(d - 1);
            List<ItineraryActivity> activities = new ArrayList<>();

            if (d == 1) {
                activities.add(activity(ItineraryActivityType.TRAVEL, LocalTime.of(8, 0),
                        "Travel to " + intent.destination(),
                        "Depart for " + intent.destination() + " via preferred transport.", null));
                if (topStay != null) {
                    activities.add(activity(ItineraryActivityType.CHECK_IN, LocalTime.of(14, 0),
                            "Check in — " + topStay.getTitle(),
                            topStay.getDescription() != null ? topStay.getDescription() : "Settle in and rest.",
                            topStay.getBookingLink()));
                } else {
                    activities.add(activity(ItineraryActivityType.CHECK_IN, LocalTime.of(14, 0),
                            "Check in", "Arrive and check in to accommodation.", null));
                }
                activities.add(activity(ItineraryActivityType.MEAL, LocalTime.of(19, 30),
                        "Dinner", "Local cuisine near your stay.", null));
            } else if (d == intent.durationDays()) {
                activities.add(activity(ItineraryActivityType.SIGHTSEEING, LocalTime.of(9, 0),
                        "Final explorations", "Last-minute sightseeing before departure.", null));
                activities.add(activity(ItineraryActivityType.TRAVEL, LocalTime.of(15, 0),
                        "Return journey", "Head back home.", null));
            } else {
                if (!places.isEmpty() && placeIdx < places.size()) {
                    PlaceCardDto place = places.get(placeIdx++);
                    activities.add(activity(ItineraryActivityType.SIGHTSEEING, LocalTime.of(9, 30),
                            place.getName(),
                            "Visit " + place.getName() + (place.getCity() != null ? " in " + place.getCity() : "") + ".",
                            place.getSlug() != null ? "/places/" + place.getSlug() : null));
                } else if (!intent.landmarks().isEmpty()) {
                    String landmark = intent.landmarks().get((d - 2) % intent.landmarks().size());
                    activities.add(activity(ItineraryActivityType.SIGHTSEEING, LocalTime.of(9, 30),
                            landmark, "Explore " + landmark + ".", null));
                } else {
                    activities.add(activity(ItineraryActivityType.SIGHTSEEING, LocalTime.of(9, 30),
                            "City exploration", "Discover highlights of " + intent.destination() + ".", null));
                }
                activities.add(activity(ItineraryActivityType.MEAL, LocalTime.of(13, 0),
                        "Lunch break", "Try a local restaurant.", null));
                if (rankedCards != null && !rankedCards.isEmpty()) {
                    PlannerListingCard extra = rankedCards.get((d - 2) % rankedCards.size());
                    activities.add(activity(ItineraryActivityType.TRANSPORT, LocalTime.of(16, 0),
                            extra.getTitle(), extra.getDescription(), extra.getBookingLink()));
                }
            }

            days.add(new ItineraryDayPlan(d, date, "Day " + d + " — " + intent.destination(), activities));
        }
        return days;
    }

    private static ItineraryActivity activity(
            ItineraryActivityType type, LocalTime time, String title, String description, String link) {
        return new ItineraryActivity(type, time, title, description, link);
    }

    private static PlannerListingCard first(List<PlannerListingCard> list) {
        return list == null || list.isEmpty() ? null : list.get(0);
    }
}
