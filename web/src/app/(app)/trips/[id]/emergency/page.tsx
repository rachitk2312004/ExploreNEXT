"use client";

import { use, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { getEmergency, getTrip, type EmergencyType } from "@/lib/api/trips";
import { getApiErrorMessage } from "@/lib/api/errors";
import { useAuthStore } from "@/store/auth-store";
import { isPremiumUser } from "@/lib/premium";
import { ArrowLeft, Lock, Phone, Navigation } from "lucide-react";
import { cn } from "@/lib/utils";

const CATEGORIES: { type: EmergencyType; label: string; emoji: string }[] = [
  { type: "HOSPITAL", label: "Hospitals", emoji: "🏥" },
  { type: "POLICE", label: "Police", emoji: "👮" },
  { type: "GARAGE", label: "Garages", emoji: "🔧" },
  { type: "PHARMACY", label: "Pharmacies", emoji: "💊" },
];

export default function EmergencyPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const user = useAuthStore((s) => s.user);
  const isPremium = isPremiumUser(user);

  const [category, setCategory] = useState<EmergencyType | null>(null);

  const tripQuery = useQuery({
    queryKey: ["trip", id],
    queryFn: () => getTrip(id),
    enabled: isPremium,
  });

  const { data, isLoading, isError, error } = useQuery({
    queryKey: ["emergency", id, category],
    queryFn: () => getEmergency(id, category!),
    enabled: isPremium && !!category,
    retry: false,
  });

  const search = data?.data;
  const results = search?.locations ?? [];
  const helplines = search?.helplines ?? [];
  const lat = tripQuery.data?.data?.destinationLat;
  const lng = tripQuery.data?.data?.destinationLng;
  const mapQuery =
    lat != null && lng != null
      ? `${lat},${lng}`
      : encodeURIComponent(
          [tripQuery.data?.data?.destinationCity, tripQuery.data?.data?.destinationState]
            .filter(Boolean)
            .join(", ") || "India"
        );

  return (
    <div className="relative flex min-h-[70vh] flex-col rounded-2xl bg-primary-dark">
      {!isPremium && (
        <div className="absolute inset-0 z-20 flex flex-col items-center justify-center bg-primary-dark/90 px-6 text-center backdrop-blur-md">
          <Lock className="h-12 w-12 text-accent" />
          <h2 className="mt-4 font-display text-2xl font-semibold text-white">Premium emergency support</h2>
          <p className="mt-2 max-w-sm text-white/80">
            Find nearby hospitals, police, and garages when you need help on the road.
          </p>
          <Link href="/subscription" className="mt-6">
            <Button>Upgrade to Premium</Button>
          </Link>
        </div>
      )}

      <main className={cn("flex flex-1 flex-col", !isPremium && "blur-md")}>
        <div className="px-4 pt-2">
          <Link
            href={`/trips/${id}`}
            className="inline-flex items-center gap-1 text-sm text-white/80 hover:text-white"
          >
            <ArrowLeft className="h-4 w-4" /> Back to trip
          </Link>
          <h1 className="mt-4 font-display text-2xl font-semibold text-white">Emergency support</h1>
          <p className="text-sm text-white/70">Near your trip destination</p>
        </div>

        <div className="mt-4 flex-1 bg-border/30">
          {lat != null && lng != null ? (
            <iframe
              title="Emergency map"
              className="h-full min-h-[40vh] w-full border-0 opacity-80"
              loading="lazy"
              src={`https://maps.google.com/maps?q=${mapQuery}&z=12&output=embed`}
            />
          ) : (
            <div className="flex min-h-[40vh] items-center justify-center px-6 text-center text-sm text-white/70">
              Destination coordinates are missing for this trip. Set a destination with a map location to
              search nearby facilities.
            </div>
          )}
        </div>

        <div className="border-t border-white/10 bg-primary-dark/95 p-4 backdrop-blur-md">
          <div className="mx-auto flex max-w-lg flex-wrap gap-2">
            {CATEGORIES.map((c) => (
              <button
                key={c.type}
                type="button"
                onClick={() => setCategory(c.type)}
                className={cn(
                  "flex min-w-[22%] flex-1 flex-col items-center gap-1 rounded-[14px] border py-3 text-sm font-medium transition-all",
                  category === c.type
                    ? "border-accent bg-accent/20 text-white"
                    : "border-white/20 text-white/80"
                )}
              >
                <span className="text-xl">{c.emoji}</span>
                {c.label}
              </button>
            ))}
          </div>

          {category && isPremium && (
            <div className="mx-auto mt-4 max-h-64 max-w-lg space-y-3 overflow-y-auto">
              {isLoading && <p className="text-center text-sm text-white/70">Searching nearby…</p>}
              {isError && (
                <p className="rounded-xl bg-red-500/20 p-3 text-sm text-white">
                  {getApiErrorMessage(error, "Could not load emergency locations.")}
                </p>
              )}
              {!isLoading && !isError && results.length === 0 && (
                <p className="text-center text-sm text-white/70">
                  No nearby results from the places provider.
                </p>
              )}
              {!isLoading &&
                results.slice(0, 8).map((r, i) => {
                  const rLat = r.latitude ?? r.lat;
                  const rLng = r.longitude ?? r.lng;
                  return (
                    <div
                      key={r.id ?? `${r.name}-${i}`}
                      className="flex items-center justify-between gap-3 rounded-[12px] bg-white/10 p-3 text-white"
                    >
                      <div>
                        <p className="font-medium">{r.name}</p>
                        <p className="text-xs text-white/70">
                          {Number(r.distanceKm ?? 0).toFixed(1)} km away
                          {r.source ? ` · ${r.source}` : ""}
                        </p>
                        {r.phone ? (
                          <p className="mt-1 flex items-center gap-1 text-xs text-accent">
                            <Phone className="h-3 w-3" /> {r.phone}
                            {r.phoneVerified ? "" : ""}
                          </p>
                        ) : (
                          <p className="mt-1 text-xs text-white/50">Phone not provided by places data</p>
                        )}
                      </div>
                      {rLat != null && rLng != null ? (
                        <a
                          href={`https://www.google.com/maps/dir/?api=1&destination=${rLat},${rLng}`}
                          target="_blank"
                          rel="noreferrer"
                        >
                          <Button size="sm" variant="outline" className="shrink-0 gap-1 border-white/30 text-white">
                            <Navigation className="h-3 w-3" /> Directions
                          </Button>
                        </a>
                      ) : null}
                    </div>
                  );
                })}

              {helplines.length > 0 && (
                <div className="rounded-xl border border-white/15 bg-white/5 p-3">
                  <p className="text-xs font-semibold uppercase tracking-wide text-white/60">
                    Official helplines
                  </p>
                  <ul className="mt-2 space-y-1">
                    {helplines.map((h) => (
                      <li key={`${h.name}-${h.number}`} className="flex justify-between text-sm text-white">
                        <span>{h.name}</span>
                        <a className="text-accent" href={`tel:${h.number}`}>
                          {h.number}
                        </a>
                      </li>
                    ))}
                  </ul>
                  {search?.notice ? (
                    <p className="mt-2 text-[11px] leading-relaxed text-white/50">{search.notice}</p>
                  ) : null}
                </div>
              )}
            </div>
          )}
        </div>
      </main>
    </div>
  );
}
