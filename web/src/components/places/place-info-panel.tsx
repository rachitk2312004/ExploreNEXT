"use client";

import Link from "next/link";
import { BadgeCheck, Star, Clock, Ticket, Users, Bookmark } from "lucide-react";
import { Button } from "@/components/ui/button";
import type { PlaceDetail } from "@/lib/api/places";
import { cn } from "@/lib/utils";

interface PlaceInfoPanelProps {
  place: PlaceDetail;
  onSave?: () => void;
  saved?: boolean;
}

export function PlaceInfoPanel({ place, onSave, saved }: PlaceInfoPanelProps) {
  const rating = Number(place.averageRating) || 0;
  const category = place.categories?.[0]?.name;

  return (
    <div className="card-tactile space-y-4 p-6 lg:sticky lg:top-24">
      <div>
        {category && (
          <span className="text-xs font-medium uppercase tracking-wide text-accent">{category}</span>
        )}
        <h1 className="mt-1 font-display text-2xl font-semibold text-primary sm:text-3xl">{place.name}</h1>
        {place.verified && (
          <span className="mt-2 inline-flex items-center gap-1 rounded-full bg-accent/15 px-2.5 py-1 text-xs font-medium text-accent">
            <BadgeCheck className="h-3.5 w-3.5" /> Verified
          </span>
        )}
      </div>

      <div className="flex items-center gap-2 text-sm">
        <Star className="h-5 w-5 fill-amber-400 text-amber-400" />
        <span className="font-semibold text-primary">{rating.toFixed(1)}</span>
        <span className="text-text-secondary">({place.totalReviews} reviews)</span>
      </div>

      <ul className="space-y-2 text-sm text-text-secondary">
        <li className="flex items-center gap-2">
          <Ticket className="h-4 w-4 text-primary" />
          {place.ticket?.freeEntry
            ? "Free entry"
            : place.ticket?.adultPrice != null
              ? `₹${place.ticket.adultPrice} entry`
              : "Entry fee varies"}
        </li>
        {place.timing?.openingTime && (
          <li className="flex items-center gap-2">
            <Clock className="h-4 w-4 text-primary" />
            {place.timing.openingTime} – {place.timing.closingTime ?? "—"}
          </li>
        )}
        {place.timing?.bestVisitTime && (
          <li className="rounded-full bg-background px-3 py-1 text-xs font-medium text-primary inline-flex">
            Best: {place.timing.bestVisitTime}
          </li>
        )}
        {place.restriction?.minAge != null && (
          <li className="flex items-center gap-2">
            <Users className="h-4 w-4 text-primary" />
            Age {place.restriction.minAge}
            {place.restriction.maxAge ? `–${place.restriction.maxAge}` : "+"}
            {place.restriction.genderRestriction
              ? ` · ${place.restriction.genderRestriction}`
              : ""}
          </li>
        )}
      </ul>

      <div className="flex flex-col gap-2 pt-2">
        <Link href={`/trips?place=${place.slug}`}>
          <Button className="w-full">Add to Trip</Button>
        </Link>
        <Button
          variant="outline"
          className={cn(
            "w-full gap-2 transition-all",
            saved
              ? "border-[#D4A853]/40 bg-[#D4A853]/10 text-[#D4A853] hover:bg-[#D4A853]/15"
              : ""
          )}
          onClick={onSave}
        >
          <Bookmark className={cn("h-4 w-4", saved && "fill-[#D4A853] text-[#D4A853]")} />
          {saved ? "Saved ✓" : "Save"}
        </Button>
      </div>
    </div>
  );
}
