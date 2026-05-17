"use client";

import { useState } from "react";
import Link from "next/link";
import { ChevronDown, Clock, MapPin, X, Car, Hotel, Loader2 } from "lucide-react";
import type { ItineraryDay } from "@/lib/api/trips";
import { formatDayLabel, formatInr } from "@/lib/trips/format";
import { cn } from "@/lib/utils";

interface ItineraryTimelineProps {
  days: ItineraryDay[];
  editable?: boolean;
  removingPlaceId?: string | null;
  onRemovePlace?: (placeId: string) => void;
}

export function ItineraryTimeline({
  days,
  editable,
  removingPlaceId,
  onRemovePlace,
}: ItineraryTimelineProps) {
  const [openDays, setOpenDays] = useState<Record<number, boolean>>(
    Object.fromEntries(days.map((d) => [d.dayNumber, true]))
  );

  const toggleDay = (n: number) =>
    setOpenDays((prev) => ({ ...prev, [n]: !prev[n] }));

  return (
    <div className="space-y-4">
      {days.map((day) => {
        const open = openDays[day.dayNumber] ?? true;
        return (
          <article key={day.dayNumber} className="card-tactile overflow-hidden">
            <button
              type="button"
              onClick={() => toggleDay(day.dayNumber)}
              className="flex w-full items-center justify-between gap-4 p-5 text-left"
            >
              <div>
                <h3 className="font-display text-lg font-semibold text-primary">
                  {formatDayLabel(day.planDate, day.dayNumber)}
                </h3>
                {day.title && <p className="text-sm text-text-secondary">{day.title}</p>}
              </div>
              <ChevronDown
                className={cn("h-5 w-5 text-text-secondary transition-transform", open && "rotate-180")}
              />
            </button>
            {open && (
              <div className="border-t border-border px-5 pb-5">
                <ol className="relative space-y-0 border-l-2 border-accent/30 pl-6">
                  {day.places.map((place, i) => (
                    <li key={place.id ?? i} className="relative pb-8 last:pb-2">
                      <span className="absolute -left-[31px] flex h-6 w-6 items-center justify-center rounded-full bg-accent text-xs font-bold text-white">
                        {i + 1}
                      </span>
                      {place.distanceFromPrevKm != null && i > 0 && (
                        <div className="mb-3 flex items-center gap-2 rounded-lg bg-background px-3 py-2 text-xs text-text-secondary">
                          <Car className="h-3.5 w-3.5" />
                          {Number(place.distanceFromPrevKm).toFixed(1)} km · ~{Math.round(Number(place.distanceFromPrevKm) * 3)} min
                        </div>
                      )}
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <p className="flex items-center gap-2 text-xs text-accent">
                            <Clock className="h-3.5 w-3.5" />
                            {place.arrivalTime ?? "—"}
                            {place.departureTime ? ` – ${place.departureTime}` : ""}
                          </p>
                          <p className="mt-1 font-semibold text-primary">{place.placeName}</p>
                          <p className="mt-1 text-sm text-text-secondary">
                            {place.visitDurationMinutes ? `${place.visitDurationMinutes} min visit` : ""}
                            {place.entryFee != null ? ` · ${formatInr(Number(place.entryFee))} entry` : ""}
                          </p>
                          {place.placeSlug && (
                            <Link href={`/places/${place.placeSlug}`} className="mt-1 inline-flex items-center gap-1 text-xs link-accent">
                              <MapPin className="h-3 w-3" /> View place
                            </Link>
                          )}
                        </div>
                        {editable && place.id && onRemovePlace && (
                          <button
                            type="button"
                            aria-label={`Remove ${place.placeName} from itinerary`}
                            disabled={removingPlaceId === place.id}
                            onClick={(e) => {
                              e.stopPropagation();
                              onRemovePlace(place.id!);
                            }}
                            className="shrink-0 rounded-full p-1 text-text-secondary hover:bg-danger/10 hover:text-danger disabled:opacity-50"
                          >
                            {removingPlaceId === place.id ? (
                              <Loader2 className="h-4 w-4 animate-spin" />
                            ) : (
                              <X className="h-4 w-4" />
                            )}
                          </button>
                        )}
                      </div>
                    </li>
                  ))}
                </ol>
                <div className="mt-4 flex items-center gap-3 rounded-[12px] border border-dashed border-border bg-background p-4">
                  <Hotel className="h-5 w-5 text-primary" />
                  <div>
                    <p className="text-sm font-medium text-primary">Suggested stay</p>
                    <p className="text-xs text-text-secondary">Hotels near today&apos;s route — book in Explore Next</p>
                  </div>
                </div>
              </div>
            )}
          </article>
        );
      })}
    </div>
  );
}
