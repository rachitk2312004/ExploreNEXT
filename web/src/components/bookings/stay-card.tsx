"use client";

import Link from "next/link";
import { MapPin, Star, Wifi, Wind, Car } from "lucide-react";
import type { InventoryCard } from "@/lib/api/bookings";
import { formatInr } from "@/lib/trips/format";
import { AvailabilityBadge } from "@/components/bookings/availability-badge";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

function mockUnitsLeft(id: string): number {
  const n = id.charCodeAt(0) % 5;
  return n === 0 ? 0 : n;
}

export function StayCard({
  item,
  nights = 1,
  tripBudget,
  selectHref,
}: {
  item: InventoryCard;
  nights?: number;
  tripBudget?: number;
  selectHref?: string;
}) {
  const unitsLeft = mockUnitsLeft(item.id);
  const fullyBooked = unitsLeft === 0 || item.status === "INACTIVE";
  const overBudget = tripBudget != null && item.basePrice * nights > tripBudget;
  const href = selectHref ?? `/bookings/${item.id}`;

  return (
    <article
      className={cn(
        "card-tactile overflow-hidden transition-all",
        fullyBooked && "opacity-60 grayscale"
      )}
    >
      <div className="relative aspect-[16/10] bg-border">
        {item.thumbnailUrl ? (
          // eslint-disable-next-line @next/next/no-img-element
          <img src={item.thumbnailUrl} alt="" className="h-full w-full object-cover" />
        ) : (
          <div className="flex h-full items-center justify-center text-4xl">🏨</div>
        )}
        <div className="absolute left-3 top-3">
          <AvailabilityBadge unitsLeft={unitsLeft} fullyBooked={fullyBooked} />
        </div>
      </div>
      <div className="p-4">
        <p className="flex items-center gap-1 text-xs text-text-secondary">
          <Star className="h-3 w-3 fill-accent text-accent" /> 4.6 · 2.1 km from center
        </p>
        <h3 className="mt-1 font-semibold text-primary">{item.name}</h3>
        <p className="mt-1 flex items-center gap-1 text-sm text-text-secondary">
          <MapPin className="h-3.5 w-3.5" /> {item.city}
        </p>
        <div className="mt-3 flex gap-2 text-text-secondary">
          <Wifi className="h-4 w-4" />
          <Wind className="h-4 w-4" />
          <Car className="h-4 w-4" />
        </div>
        <div className="mt-4 flex items-end justify-between">
          <div>
            <p className="font-mono-data text-lg font-semibold text-primary">
              {formatInr(item.basePrice)}
              <span className="text-sm font-normal text-text-secondary"> / night</span>
            </p>
            {nights > 1 && (
              <p className="text-xs text-text-secondary">
                {formatInr(item.basePrice * nights)} for {nights} nights
              </p>
            )}
            {overBudget && <p className="text-xs text-warning">Above trip budget</p>}
          </div>
          {fullyBooked ? (
            <Button variant="outline" size="sm" disabled>
              Join waitlist
            </Button>
          ) : (
            <Link href={href}>
              <Button size="sm">Select</Button>
            </Link>
          )}
        </div>
      </div>
    </article>
  );
}
