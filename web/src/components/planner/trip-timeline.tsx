"use client";

import type { ItineraryDayPlan } from "@/lib/api/planner";
import Link from "next/link";

const TYPE_COLORS: Record<string, string> = {
  CHECK_IN: "bg-emerald-500/15 text-emerald-700",
  TRAVEL: "bg-blue-500/15 text-blue-700",
  MEAL: "bg-orange-500/15 text-orange-700",
  SIGHTSEEING: "bg-purple-500/15 text-purple-700",
  TRANSPORT: "bg-sky-500/15 text-sky-700",
};

export function PlannerTripTimeline({ days }: { days: ItineraryDayPlan[] }) {
  return (
    <div className="space-y-8">
      {days.map((day) => (
        <div key={day.dayNumber} className="relative border-l-2 border-accent/30 pl-6">
          <div className="absolute -left-[9px] top-0 h-4 w-4 rounded-full bg-accent" />
          <h3 className="font-display text-lg font-semibold text-primary">
            {day.title || `Day ${day.dayNumber}`}
          </h3>
          <p className="text-xs text-text-muted">{day.date}</p>
          <ul className="mt-4 space-y-3">
            {day.activities.map((act, i) => (
              <li key={i} className="rounded-lg border border-border bg-surface/40 px-4 py-3">
                <div className="flex flex-wrap items-center gap-2">
                  <span
                    className={`rounded-full px-2 py-0.5 text-[10px] font-semibold uppercase ${
                      TYPE_COLORS[act.type] ?? "bg-muted text-text-secondary"
                    }`}
                  >
                    {act.type.replace("_", " ")}
                  </span>
                  {act.time && <span className="text-xs text-text-muted">{act.time}</span>}
                </div>
                <p className="mt-1 font-medium text-primary">{act.title}</p>
                {act.description && <p className="mt-0.5 text-sm text-text-secondary">{act.description}</p>}
                {act.bookingLink && (
                  <Link href={act.bookingLink} className="mt-2 inline-block text-xs link-accent">
                    Book →
                  </Link>
                )}
              </li>
            ))}
          </ul>
        </div>
      ))}
    </div>
  );
}
