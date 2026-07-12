"use client";

import { use, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import {
  getTrip,
  duplicateTrip,
  removeItineraryPlace,
  addItineraryPlace,
  deleteTrip,
  canDeleteTrip,
  type TripDetail,
} from "@/lib/api/trips";
import { AddTripPlacePanel } from "@/components/trips/add-trip-place-panel";
import { ItineraryTimeline } from "@/components/trips/itinerary-timeline";
import { BudgetIntelligencePanel } from "@/components/trips/budget-intelligence-panel";
import { WeatherStrip } from "@/components/trips/weather-strip";
import { TripMapPanel } from "@/components/trips/trip-map-panel";
import { TripActionBar } from "@/components/trips/trip-action-bar";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { MapPin, Users, Copy, Shield, Sparkles, Trash2 } from "lucide-react";

export default function TripDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const router = useRouter();
  const [title, setTitle] = useState("");
  const queryClient = useQueryClient();

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["trip", id],
    queryFn: async () => {
      const res = await getTrip(id);
      if (res.data?.title) setTitle(res.data.title);
      return res;
    },
  });

  const trip = data?.data as TripDetail | undefined;
  const days = trip?.itinerary?.days ?? [];
  const weather = trip?.weather ?? [];
  const existingPlaceIds = useMemo(
    () =>
      days.flatMap((d) =>
        d.places.map((p) => p.externalPlaceId ?? p.id).filter(Boolean)
      ) as string[],
    [days]
  );

  const removePlace = useMutation({
    mutationFn: (placeId: string) => removeItineraryPlace(id, placeId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["trip", id] });
    },
  });

  const addPlace = useMutation({
    mutationFn: ({ placeId, day }: { placeId: string; day: number }) =>
      addItineraryPlace(id, placeId, day),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["trip", id] });
    },
  });

  const removeTrip = useMutation({
    mutationFn: () => deleteTrip(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["my-trips"] });
      queryClient.invalidateQueries({ queryKey: ["trips"] });
      router.push("/profile/trips");
    },
  });

  const dup = async () => {
    const res = await duplicateTrip(id);
    if (res.data?.id) window.location.href = `/trips/${res.data.id}`;
  };

  if (isLoading) {
    return (
      <div className="min-h-[40vh]">
        <div className="mx-auto max-w-6xl animate-pulse space-y-4 px-4">
          <div className="h-12 w-2/3 rounded-xl bg-border" />
          <div className="h-64 rounded-xl bg-border" />
        </div>
      </div>
    );
  }

  if (!trip) {
    return (
      <div className="min-h-[40vh] text-center text-primary">
        <p className="mt-8">Trip not found</p>
      </div>
    );
  }

  return (
    <div className="pb-28 lg:pb-12">
      <main className="mx-auto max-w-7xl px-4 sm:px-6">
        <Link href="/profile/trips" className="text-sm link-accent hover:underline">
          ← My trips
        </Link>

        <header className="mt-4 flex flex-wrap items-start justify-between gap-4">
          <div className="min-w-0 flex-1">
            <Input
              className="max-w-xl border-none bg-transparent p-0 font-display text-2xl font-semibold text-primary shadow-none focus-visible:ring-0 sm:text-3xl"
              value={title || trip.title || trip.destinationCity}
              onChange={(e) => setTitle(e.target.value)}
            />
            <p className="mt-2 flex flex-wrap items-center gap-3 text-sm text-text-secondary">
              <span className="flex items-center gap-1">
                <MapPin className="h-4 w-4" />
                {trip.destinationCity}
                {trip.destinationState ? `, ${trip.destinationState}` : ""}
              </span>
              <span>{trip.startDate} → {trip.endDate}</span>
              <span className="flex items-center gap-1">
                <Users className="h-4 w-4" />
                {trip.memberCount} travelers
              </span>
            </p>
            <span className="mt-2 inline-flex items-center gap-1 rounded-full bg-accent/15 px-3 py-1 text-xs font-medium text-accent">
              <Sparkles className="h-3 w-3" /> {trip.status}
            </span>
          </div>
          <div className="flex flex-wrap gap-2">
            <Link href={`/trips/${id}/members`}>
              <Button variant="outline" size="sm">
                Members
              </Button>
            </Link>
            <Link href={`/trips/${id}/emergency`}>
              <Button variant="outline" size="sm" className="gap-1">
                <Shield className="h-4 w-4" /> Emergency
              </Button>
            </Link>
            <Button variant="outline" size="sm" onClick={dup}>
              <Copy className="mr-1 h-4 w-4" /> Duplicate
            </Button>
            {canDeleteTrip(trip.status) && (
              <Button
                variant="outline"
                size="sm"
                className="gap-1 text-danger hover:border-danger/40 hover:bg-danger/10"
                disabled={removeTrip.isPending}
                onClick={() => {
                  if (window.confirm("Delete this trip? This cannot be undone.")) {
                    removeTrip.mutate();
                  }
                }}
              >
                <Trash2 className="h-4 w-4" /> Delete
              </Button>
            )}
          </div>
        </header>

        {weather.length > 0 && (
          <div className="mt-6">
            <WeatherStrip days={weather} />
          </div>
        )}

        <div className="mt-8 lg:grid lg:grid-cols-[1fr_340px] lg:gap-8">
          <section>
            <AddTripPlacePanel
              city={trip.destinationCity}
              dayCount={days.length || 1}
              existingPlaceIds={existingPlaceIds}
              adding={addPlace.isPending}
              onAdd={async (placeId, dayNumber) => {
                await addPlace.mutateAsync({ placeId, day: dayNumber });
              }}
            />
            {days.length > 0 ? (
              <ItineraryTimeline
                days={days}
                editable
                removingPlaceId={removePlace.isPending ? (removePlace.variables ?? null) : null}
                onRemovePlace={(placeId) => removePlace.mutate(placeId)}
              />
            ) : (
              <div className="card-tactile p-8 text-center text-text-secondary">
                No itinerary yet.{" "}
                <Link href="/trips" className="link-accent">
                  Generate from planner
                </Link>
              </div>
            )}
          </section>

          <aside className="mt-8 space-y-6 lg:mt-0">
            <TripMapPanel
              days={days}
              lat={trip.destinationLat}
              lng={trip.destinationLng}
              city={trip.destinationCity}
            />
            {trip.budget && (
              <BudgetIntelligencePanel budget={trip.budget} />
            )}
            {!trip.budget && (
              <div className="card-tactile p-4 text-sm text-text-secondary">
                Budget analysis loads after itinerary generation.
              </div>
            )}
          </aside>
        </div>

        <TripActionBar tripId={id} shareToken={trip.shareToken} />
        <Button className="mt-6" variant="ghost" size="sm" onClick={() => refetch()}>
          Refresh trip data
        </Button>
      </main>
    </div>
  );
}
