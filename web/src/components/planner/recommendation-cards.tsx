"use client";

import Link from "next/link";
import type { PlannerListingCard } from "@/lib/api/planner";
import { formatInr } from "@/lib/trips/format";
import { Star } from "lucide-react";

export function PlannerRecommendationCards({ items }: { items: PlannerListingCard[] }) {
  return (
    <div className="grid gap-4 sm:grid-cols-2">
      {items.map((item) => (
        <article
          key={`${item.entityType}-${item.id}`}
          className="overflow-hidden rounded-xl border border-border bg-surface/50"
        >
          {item.imageUrl && (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={item.imageUrl} alt="" className="h-32 w-full object-cover" />
          )}
          <div className="p-4">
            <p className="text-xs font-medium uppercase tracking-wide text-accent">{item.entityType}</p>
            <h3 className="mt-1 font-semibold text-primary">{item.title}</h3>
            {item.city && <p className="text-xs text-text-secondary">{item.city}</p>}
            <div className="mt-2 flex items-center justify-between">
              <span className="font-mono-data text-sm text-primary">
                {item.totalPrice != null
                  ? formatInr(item.totalPrice)
                  : item.pricePerNight != null
                    ? `${formatInr(item.pricePerNight)}/night`
                    : "—"}
              </span>
              {item.rating != null && (
                <span className="flex items-center gap-1 text-xs text-text-secondary">
                  <Star className="h-3 w-3 fill-amber-400 text-amber-400" />
                  {item.rating.toFixed(1)}
                </span>
              )}
            </div>
            {(item.bookingLink || item.entityType) && (
              <Link
                href={item.bookingLink ?? `/${item.entityType.toLowerCase()}s/${item.id}`}
                className="mt-3 inline-block text-sm font-medium link-accent"
              >
                View & book →
              </Link>
            )}
          </div>
        </article>
      ))}
    </div>
  );
}
