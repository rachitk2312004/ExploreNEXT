"use client";

import { use } from "react";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Navbar } from "@/components/layout/navbar";
import { getSharedTrip } from "@/lib/api/trips";
import { Button } from "@/components/ui/button";

export default function SharedTripPage({ params }: { params: Promise<{ token: string }> }) {
  const { token } = use(params);
  const { data, isLoading, isError } = useQuery({
    queryKey: ["shared-trip", token],
    queryFn: () => getSharedTrip(token),
    enabled: !!token,
  });
  const trip = data?.data;

  return (
    <div className="page-shell min-h-screen">
      <Navbar />
      <main className="mx-auto max-w-3xl px-4 py-10">
        {isLoading ? (
          <p className="text-center text-text-secondary">Loading shared trip…</p>
        ) : isError || !trip ? (
          <div className="text-center">
            <h1 className="font-display text-2xl font-semibold text-primary">Trip not found</h1>
            <p className="mt-2 text-text-secondary">This share link is invalid or expired.</p>
            <Link href="/trips" className="mt-6 inline-block">
              <Button>Browse your trips</Button>
            </Link>
          </div>
        ) : (
          <>
            <p className="text-center text-xs uppercase tracking-widest text-text-muted">Shared trip</p>
            <h1 className="mt-2 text-center font-display text-3xl font-bold text-primary">
              {trip.title ?? trip.destinationCity}
            </h1>
            <p className="mt-2 text-center text-text-secondary">
              {trip.destinationCity}
              {trip.destinationState ? `, ${trip.destinationState}` : ""} · {trip.startDate} – {trip.endDate}
            </p>
            {trip.itinerary?.days?.length ? (
              <ul className="mt-10 space-y-6">
                {trip.itinerary.days.map((day) => (
                  <li key={day.dayNumber} className="card-tactile p-5">
                    <h2 className="font-semibold text-primary">
                      Day {day.dayNumber}
                      {day.planDate ? ` · ${day.planDate}` : ""}
                    </h2>
                    <ul className="mt-3 space-y-2 text-sm text-text-secondary">
                      {(day.places ?? []).map((p, i) => (
                        <li key={`${day.dayNumber}-${i}`}>
                          {p.placeName}
                        </li>
                      ))}
                    </ul>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="mt-10 text-center text-text-secondary">Itinerary not generated yet.</p>
            )}
          </>
        )}
      </main>
    </div>
  );
}
