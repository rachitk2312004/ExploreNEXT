"use client";

import { useQuery } from "@tanstack/react-query";
import { listTrips, getTrip, type TripSummary } from "@/lib/api/trips";
import { getFeed } from "@/lib/api/social";

const UPCOMING: TripSummary["status"][] = ["DRAFT", "PLANNED", "ACTIVE"];
const VISITED: TripSummary["status"][] = ["COMPLETED"];

function countItineraryPlaces(
  trips: TripSummary[],
  statuses: TripSummary["status"][]
): Promise<number> {
  const ids = trips.filter((t) => statuses.includes(t.status)).map((t) => t.id);
  if (ids.length === 0) return Promise.resolve(0);

  return Promise.allSettled(ids.slice(0, 12).map((id) => getTrip(id))).then((results) => {
    let total = 0;
    for (const r of results) {
      if (r.status !== "fulfilled" || !r.value.data?.itinerary?.days) continue;
      for (const day of r.value.data.itinerary.days) {
        total += day.places?.length ?? 0;
      }
    }
    return total;
  });
}

export interface TravelStats {
  trips: number;
  placesToVisit: number;
  placesVisited: number;
  stories: number;
  reviews: number;
  savedPlaces: number;
  hasActiveJourney: boolean;
}

export function useTravelStats(userId?: string) {
  return useQuery({
    queryKey: ["travel-stats", userId],
    enabled: !!userId,
    staleTime: 60_000,
    queryFn: async (): Promise<TravelStats> => {
      const [tripsRes, feedRes] = await Promise.all([
        listTrips(0),
        userId ? getFeed(undefined, 50).catch(() => null) : Promise.resolve(null),
      ]);

      const trips = tripsRes.data?.content ?? [];
      const tripTotal = tripsRes.data?.totalElements ?? trips.length;

      const [placesToVisit, placesVisited] = await Promise.all([
        countItineraryPlaces(trips, UPCOMING),
        countItineraryPlaces(trips, VISITED),
      ]);

      let stories = 0;
      if (userId && feedRes?.data?.content) {
        stories = feedRes.data.content.filter((p) => p.userId === userId).length;
      }

      return {
        trips: tripTotal,
        placesToVisit,
        placesVisited,
        stories,
        reviews: 0,
        savedPlaces: 0,
        hasActiveJourney: tripTotal > 0 || placesToVisit > 0 || placesVisited > 0 || stories > 0,
      };
    },
  });
}
