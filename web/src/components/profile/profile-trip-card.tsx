"use client";

import Link from "next/link";
import { Trash2 } from "lucide-react";
import type { TripSummary } from "@/lib/api/trips";
import { canDeleteTrip } from "@/lib/api/trips";
import { cn } from "@/lib/utils";
import { Button } from "@/components/ui/button";

const COVER =
  "https://images.unsplash.com/photo-1469854523086-cc02afe5c88b?auto=format&fit=crop&w=800&q=80";

function formatTripDates(start: string, end: string) {
  const s = new Date(start);
  const e = new Date(end);
  const nights = Math.max(
    1,
    Math.round((e.getTime() - s.getTime()) / (1000 * 60 * 60 * 24))
  );
  const fmt = (d: Date) =>
    d.toLocaleDateString("en-IN", { day: "numeric", month: "short" });
  return `${fmt(s)} – ${fmt(e)} · ${nights} night${nights > 1 ? "s" : ""}`;
}

function statusLabel(status: TripSummary["status"]) {
  switch (status) {
    case "COMPLETED":
      return { text: "Completed", className: "bg-success text-white" };
    case "DRAFT":
      return { text: "Draft", className: "bg-surface-alt text-text-muted" };
    case "CANCELLED":
      return { text: "Cancelled", className: "bg-surface-alt text-text-muted" };
    default:
      return { text: "Upcoming", className: "bg-accent text-white" };
  }
}

export function ProfileTripCard({
  trip,
  onDelete,
  deleting,
}: {
  trip: TripSummary;
  onDelete?: (tripId: string) => void;
  deleting?: boolean;
}) {
  const badge = statusLabel(trip.status);
  const budget = trip.budgetAmount ?? trip.totalEstimatedCost ?? 0;
  const deletable = canDeleteTrip(trip.status) && onDelete;

  return (
    <article className="group overflow-hidden rounded-[var(--radius-card)] bg-surface shadow-[var(--shadow-card)] transition-shadow duration-200 hover:shadow-[var(--shadow-elevated)]">
      <Link href={`/trips/${trip.id}`} className="block">
        <div className="relative h-40 overflow-hidden">
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img
            src={COVER}
            alt=""
            className="h-full w-full object-cover transition-transform duration-300 group-hover:scale-105"
          />
          <span
            className={cn(
              "absolute left-3 top-3 rounded-[var(--radius-pill)] px-2.5 py-1 text-[11px] font-semibold uppercase tracking-wide",
              badge.className
            )}
          >
            {badge.text}
          </span>
        </div>
        <div className="p-4">
          <h3 className="font-display text-lg font-semibold text-text-primary">
            {trip.destinationCity}
          </h3>
          <p className="mt-1 text-[13px] text-text-secondary">
            <span aria-hidden>📅 </span>
            <span className="font-mono-data">{formatTripDates(trip.startDate, trip.endDate)}</span>
          </p>
          <div className="my-3 h-px bg-border" />
          <div className="flex items-center justify-between">
            <span className="font-mono-data text-[13px] text-text-secondary">
              ₹{budget.toLocaleString("en-IN")} budget
            </span>
            <span className="text-[13px] font-semibold text-accent">View Trip →</span>
          </div>
        </div>
      </Link>
      {deletable && (
        <div className="border-t border-border px-4 py-3">
          <Button
            type="button"
            variant="ghost"
            size="sm"
            className="w-full gap-1 text-danger hover:bg-danger/10"
            disabled={deleting}
            onClick={(e) => {
              e.preventDefault();
              if (window.confirm(`Delete trip to ${trip.destinationCity}?`)) {
                onDelete(trip.id);
              }
            }}
          >
            <Trash2 className="h-4 w-4" />
            {deleting ? "Deleting…" : "Delete trip"}
          </Button>
        </div>
      )}
    </article>
  );
}
