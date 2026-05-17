"use client";

import Link from "next/link";
import { MapPin, Star, BadgeCheck, Clock } from "lucide-react";
import type { PlaceCard as Place } from "@/lib/api/places";
import { cn } from "@/lib/utils";

interface PlaceCardProps {
  place: Place;
  className?: string;
  variant?: "default" | "reel";
}

export function PlaceCard({ place, className, variant = "default" }: PlaceCardProps) {
  const category = place.categoryNames?.[0];
  const rating = Number(place.averageRating) || 0;
  const isReel = variant === "reel";

  return (
    <Link
      href={`/places/${place.slug}`}
      className={cn(
        "group relative flex flex-col overflow-hidden rounded-2xl border border-white/8 bg-slate-900/50 shadow-[var(--shadow-card)] transition-all duration-300 hover:-translate-y-1 hover:border-cyan-500/25 hover:shadow-[0_12px_40px_rgba(0,0,0,0.4),0_0_30px_rgba(34,211,238,0.12)]",
        isReel ? "aspect-[3/4]" : "",
        className
      )}
    >
      <div className={cn("relative overflow-hidden bg-slate-800", isReel ? "absolute inset-0" : "aspect-video")}>
        {place.coverImageUrl ? (
          // eslint-disable-next-line @next/next/no-img-element
          <img
            src={place.coverImageUrl}
            alt=""
            className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-110"
          />
        ) : (
          <div className="flex h-full items-center justify-center text-slate-500">No image</div>
        )}
        <div className="absolute inset-0 bg-gradient-to-t from-[#070b14] via-transparent to-transparent opacity-80" />
        {category && (
          <span className="absolute left-3 top-3 rounded-full border border-white/10 bg-black/40 px-2.5 py-1 text-xs font-medium text-white backdrop-blur-md">
            {category}
          </span>
        )}
        {place.verified && (
          <BadgeCheck className="absolute right-3 top-3 h-6 w-6 text-cyan-400 drop-shadow-lg" />
        )}
        {isReel && (
          <div className="absolute bottom-0 left-0 right-0 p-4">
            <h3 className="font-display text-lg font-semibold text-white line-clamp-1">{place.name}</h3>
            <p className="mt-1 flex items-center gap-1 text-xs text-slate-300">
              <MapPin className="h-3 w-3" />
              {place.city}
            </p>
            <div className="mt-2 flex items-center gap-2">
              <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" />
              <span className="text-sm font-medium text-white">{rating.toFixed(1)}</span>
            </div>
          </div>
        )}
      </div>

      {!isReel && (
        <div className="flex flex-1 flex-col p-4">
          <h3 className="font-display text-xl font-semibold text-white line-clamp-1">{place.name}</h3>
          <p className="mt-1 flex items-center gap-1 text-sm text-slate-400">
            <MapPin className="h-3.5 w-3.5 shrink-0" />
            {place.city}
            {place.state ? `, ${place.state}` : ""}
          </p>
          <div className="mt-3 flex flex-wrap items-center gap-3 text-sm">
            <span className="flex items-center gap-1 text-cyan-300">
              <Star className="h-4 w-4 fill-amber-400 text-amber-400" />
              {rating.toFixed(1)}
              <span className="text-slate-500">({place.totalReviews})</span>
            </span>
            <span className="rounded-full border border-white/10 bg-white/5 px-2 py-0.5 text-xs text-slate-400">
              {place.freeEntry ? "Free entry" : "Paid"}
            </span>
            {place.openNow != null && (
              <span className="flex items-center gap-1 text-xs text-emerald-400">
                <Clock className="h-3 w-3" />
                {place.openNow ? "Open" : "Closed"}
              </span>
            )}
          </div>
          {place.shortDescription && (
            <p className="mt-2 line-clamp-2 text-xs text-slate-500">{place.shortDescription}</p>
          )}
          <span className="mt-4 inline-block text-sm font-medium text-orange-400 group-hover:underline">
            Explore →
          </span>
        </div>
      )}
    </Link>
  );
}
