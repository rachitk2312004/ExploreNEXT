"use client";

import { useState } from "react";
import { Plus, X } from "lucide-react";
import { TripPlacePicker } from "@/components/trips/trip-place-picker";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";

interface AddTripPlacePanelProps {
  city: string;
  dayCount: number;
  existingPlaceIds: string[];
  onAdd: (externalPlaceId: string, dayNumber: number) => Promise<void>;
  adding?: boolean;
}

export function AddTripPlacePanel({
  city,
  dayCount,
  existingPlaceIds,
  onAdd,
  adding,
}: AddTripPlacePanelProps) {
  const [open, setOpen] = useState(false);
  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [dayNumber, setDayNumber] = useState(1);

  const handleAdd = async () => {
    const id = selectedIds[0];
    if (!id) return;
    await onAdd(id, dayNumber);
    setSelectedIds([]);
    setOpen(false);
  };

  if (!open) {
    return (
      <Button type="button" variant="outline" size="sm" className="gap-1" onClick={() => setOpen(true)}>
        <Plus className="h-4 w-4" /> Add a site to visit
      </Button>
    );
  }

  return (
    <div className="card-tactile mt-6 space-y-4 p-5">
      <div className="flex items-center justify-between gap-2">
        <div>
          <h3 className="font-display text-lg font-semibold text-primary">Browse sites near {city}</h3>
          <p className="text-sm text-text-secondary">
            Pick one place at a time — ratings, photos, videos & reviews on the detail page.
          </p>
        </div>
        <button
          type="button"
          aria-label="Close"
          className="rounded-full p-2 text-text-secondary hover:bg-background"
          onClick={() => setOpen(false)}
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <div>
        <Label className="mb-2 block">Add to day</Label>
        <select
          className="h-11 w-full max-w-xs rounded-xl border border-border bg-surface px-3 text-sm"
          value={dayNumber}
          onChange={(e) => setDayNumber(Number(e.target.value))}
        >
          {Array.from({ length: Math.max(1, dayCount) }, (_, i) => i + 1).map((d) => (
            <option key={d} value={d}>
              Day {d}
            </option>
          ))}
        </select>
      </div>

      <TripPlacePicker
        city={city}
        selectedIds={selectedIds}
        onSelectionChange={(ids) => setSelectedIds(ids.length ? [ids[ids.length - 1]] : [])}
        excludeIds={existingPlaceIds}
      />

      <Button
        type="button"
        disabled={!selectedIds.length || adding}
        onClick={() => void handleAdd()}
      >
        {adding ? "Adding…" : "Add to itinerary"}
      </Button>
    </div>
  );
}
