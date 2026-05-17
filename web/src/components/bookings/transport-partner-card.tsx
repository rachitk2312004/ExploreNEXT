"use client";

import { Star, Users } from "lucide-react";
import { formatInr } from "@/lib/trips/format";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export interface TransportOffer {
  id: string;
  providerName: string;
  vehicleType: string;
  capacity: number;
  price: number;
  rating: number;
  pickup?: string;
  drop?: string;
}

export function TransportPartnerCard({
  offer,
  selected,
  onSelect,
}: {
  offer: TransportOffer;
  selected?: boolean;
  onSelect: () => void;
}) {
  return (
    <article
      className={cn(
        "card-tactile p-5 transition-all",
        selected && "border-2 border-accent ring-2 ring-accent/20"
      )}
    >
      <div className="flex items-start justify-between gap-4">
        <div>
          <p className="font-semibold text-primary">{offer.providerName}</p>
          <p className="text-sm text-text-secondary">{offer.vehicleType}</p>
          <p className="mt-2 flex items-center gap-3 text-xs text-text-secondary">
            <span className="flex items-center gap-1">
              <Users className="h-3.5 w-3.5" /> {offer.capacity} seats
            </span>
            <span className="flex items-center gap-1">
              <Star className="h-3.5 w-3.5 fill-accent text-accent" /> {offer.rating}
            </span>
          </p>
          {offer.pickup && (
            <p className="mt-2 text-xs text-text-secondary">
              {offer.pickup} → {offer.drop}
            </p>
          )}
        </div>
        <div className="text-right">
          <p className="font-mono-data text-lg font-semibold text-primary">{formatInr(offer.price)}</p>
          <Button size="sm" className="mt-2" variant={selected ? "default" : "outline"} onClick={onSelect}>
            {selected ? "Selected" : "Select"}
          </Button>
        </div>
      </div>
    </article>
  );
}
