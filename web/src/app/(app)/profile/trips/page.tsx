"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { Compass } from "lucide-react";
import { deleteTrip, listTrips } from "@/lib/api/trips";
import { useAuthStore } from "@/store/auth-store";
import { isPremiumUser } from "@/lib/premium";
import { FREE_SAVED_TRIPS_LIMIT } from "@/lib/constants/subscription";
import { ProfileTripCard } from "@/components/profile/profile-trip-card";
import { ProfileEmptyState } from "@/components/profile/profile-empty-state";
import { getPlanTripHref } from "@/lib/plan-trip";

export default function ProfileTripsPage() {
  const user = useAuthStore((s) => s.user);
  const premium = isPremiumUser(user);
  const queryClient = useQueryClient();

  const { data, isLoading } = useQuery({
    queryKey: ["my-trips"],
    queryFn: () => listTrips(0),
  });

  const removeTrip = useMutation({
    mutationFn: (tripId: string) => deleteTrip(tripId),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["my-trips"] }),
  });

  const trips = data?.data?.content ?? [];

  return (
    <section className="overflow-hidden rounded-[var(--radius-card)] bg-surface shadow-[var(--shadow-card)]">
      <div className="border-b border-border px-6 py-4">
        <h2 className="font-display text-xl font-semibold text-text-primary">My Trips</h2>
        <p className="mt-0.5 text-sm text-text-secondary">
          {premium
            ? "Smart itineraries and saved trip plans"
            : `Saved trips (${trips.length}/${FREE_SAVED_TRIPS_LIMIT} on Free)`}
        </p>
        {!premium && trips.length >= FREE_SAVED_TRIPS_LIMIT && (
          <p className="mt-2 text-xs text-text-secondary">
            You&apos;ve reached the Free plan limit.{" "}
            <Link href="/subscription" className="font-medium text-accent hover:underline">
              Upgrade to Premium
            </Link>{" "}
            for unlimited saved trips.
          </p>
        )}
      </div>

      {isLoading ? (
        <p className="p-8 text-center text-sm text-text-secondary">Loading trips…</p>
      ) : trips.length > 0 ? (
        <div className="grid gap-4 p-6 sm:grid-cols-2">
          {trips.map((trip) => (
            <ProfileTripCard
              key={trip.id}
              trip={trip}
              onDelete={(tripId) => removeTrip.mutate(tripId)}
              deleting={removeTrip.isPending && removeTrip.variables === trip.id}
            />
          ))}
        </div>
      ) : (
        <ProfileEmptyState
          icons={[Compass]}
          title="Your adventure awaits"
          subtitle="Plan your first trip in minutes with Explore Next Premium."
          ctaLabel={premium ? "Open planner +" : "Create a trip +"}
          ctaHref={getPlanTripHref()}
          secondaryLabel="Browse popular destinations"
          secondaryHref="/explore"
        />
      )}
    </section>
  );
}
