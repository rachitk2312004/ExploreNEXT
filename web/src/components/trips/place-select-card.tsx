"use client";

import Link from "next/link";
import { Star, MapPin, Video, BadgeCheck, ExternalLink, Check } from "lucide-react";
import type { PlaceCard } from "@/lib/api/places";
import { cn } from "@/lib/utils";

interface PlaceSelectCardProps {
  place: PlaceCard;
  selected: boolean;
  onToggle: () => void;
}

export function PlaceSelectCard({ place, selected, onToggle }: PlaceSelectCardProps) {
  const rating = Number(place.averageRating) || 0;

  return (
    <article
      className={cn(
        "relative flex flex-col overflow-hidden rounded-2xl border bg-surface transition-all",
        selected ? "border-accent ring-2 ring-accent/30" : "border-border hover:border-accent/40"
      )}
    >
      <button type="button" onClick={onToggle} className="text-left">
        <div className="relative aspect-[16/10] bg-background">
          {place.coverImageUrl ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={place.coverImageUrl} alt="" className="h-full w-full object-cover" />
          ) : (
            <div className="flex h-full items-center justify-center text-sm text-text-secondary">
              No photo
            </div>
          )}
          <div className="absolute inset-0 bg-gradient-to-t from-black/60 via-transparent to-transparent" />
          {place.hasVideo && (
            <span className="absolute left-2 top-2 flex items-center gap-1 rounded-full bg-black/50 px-2 py-0.5 text-[10px] font-medium text-white">
              <Video className="h-3 w-3" /> Video
            </span>
          )}
          <span
            className={cn(
              "absolute right-2 top-2 flex h-7 w-7 items-center justify-center rounded-full border-2",
              selected ? "border-accent bg-accent text-white" : "border-white/80 bg-black/30 text-transparent"
            )}
          >
            {selected && <Check className="h-4 w-4" />}
          </span>
        </div>
        <div className="p-4">
          <div className="flex items-start justify-between gap-2">
            <h3 className="font-display text-base font-semibold text-primary line-clamp-1">{place.name}</h3>
            {place.verified && <BadgeCheck className="h-4 w-4 shrink-0 text-accent" />}
          </div>
          <p className="mt-1 flex items-center gap-1 text-xs text-text-secondary">
            <MapPin className="h-3 w-3" />
            {place.city}
            {place.distanceKm != null && ` · ${place.distanceKm.toFixed(1)} km`}
          </p>
          <div className="mt-2 flex flex-wrap items-center gap-2 text-xs">
            <span className="flex items-center gap-1 font-medium text-primary">
              <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" />
              {rating.toFixed(1)}
              <span className="font-normal text-text-secondary">({place.totalReviews} reviews)</span>
            </span>
            <span className="rounded-full bg-background px-2 py-0.5 text-text-secondary">
              {place.freeEntry ? "Free entry" : "Paid"}
            </span>
          </div>
          {place.shortDescription && (
            <p className="mt-2 line-clamp-2 text-xs text-text-secondary">{place.shortDescription}</p>
          )}
        </div>
      </button>
      <Link
        href={`/places/${place.slug}`}
        target="_blank"
        rel="noopener noreferrer"
        className="mx-4 mb-4 inline-flex items-center gap-1 text-xs link-accent hover:underline"
        onClick={(e) => e.stopPropagation()}
      >
        Photos, videos & reviews <ExternalLink className="h-3 w-3" />
      </Link>
    </article>
  );
}
