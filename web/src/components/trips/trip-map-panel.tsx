"use client";

import type { ItineraryDay } from "@/lib/api/trips";

interface TripMapPanelProps {
  days: ItineraryDay[];
  lat?: number;
  lng?: number;
  city?: string;
}

export function TripMapPanel({ days, lat, lng, city }: TripMapPanelProps) {
  const stops = days.flatMap((d) => d.places.map((p) => p.placeName));
  const q = city ?? "India";
  const embed =
    lat != null && lng != null
      ? `https://maps.google.com/maps?q=${lat},${lng}&z=11&output=embed`
      : `https://maps.google.com/maps?q=${encodeURIComponent(q)}&z=10&output=embed`;

  return (
    <div className="card-tactile overflow-hidden p-0">
      <div className="border-b border-border p-4">
        <h3 className="font-display text-lg font-semibold text-primary">Route map</h3>
        <ol className="mt-2 max-h-32 space-y-1 overflow-y-auto text-xs text-text-secondary">
          {stops.map((name, i) => (
            <li key={`${name}-${i}`}>
              <span className="font-mono-data text-accent">{i + 1}.</span> {name}
            </li>
          ))}
        </ol>
      </div>
      <iframe title="Trip route" src={embed} className="h-64 w-full border-0" loading="lazy" />
    </div>
  );
}
