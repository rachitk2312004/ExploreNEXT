"use client";

import { getCategoryUi } from "@/lib/constants/place-categories";
import type { Category } from "@/lib/api/places";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";

export interface PlaceFilters {
  categories: string[];
  minRating: number;
  freeOnly: boolean | null;
  bestVisitTime: string | null;
  radiusKm: number;
}

interface PlacesFilterSidebarProps {
  categories: Category[];
  filters: PlaceFilters;
  onChange: (f: PlaceFilters) => void;
}

const VISIT_TIMES = [
  { id: "morning", label: "Morning" },
  { id: "afternoon", label: "Afternoon" },
  { id: "evening", label: "Evening" },
];

export function PlacesFilterSidebar({ categories, filters, onChange }: PlacesFilterSidebarProps) {
  const set = (patch: Partial<PlaceFilters>) => onChange({ ...filters, ...patch });

  const toggleCat = (slug: string) => {
    set({
      categories: filters.categories.includes(slug)
        ? filters.categories.filter((s) => s !== slug)
        : [...filters.categories, slug],
    });
  };

  return (
    <aside className="hidden w-64 shrink-0 lg:block">
      <div className="sticky top-24 space-y-8 rounded-[14px] border border-border bg-surface p-5">
        <div>
          <h2 className="font-display text-lg font-semibold text-primary">Filters</h2>
        </div>

        <div>
          <Label className="mb-3 block text-xs uppercase tracking-wide text-text-secondary">Category</Label>
          <div className="space-y-2">
            {categories.map((c) => {
              const ui = getCategoryUi(c.slug);
              const checked = filters.categories.includes(c.slug);
              return (
                <label
                  key={c.id}
                  className="flex cursor-pointer items-center gap-2 text-sm text-text-primary"
                >
                  <input
                    type="checkbox"
                    checked={checked}
                    onChange={() => toggleCat(c.slug)}
                    className="rounded border-border"
                  />
                  <span>{ui.emoji}</span>
                  {c.name}
                </label>
              );
            })}
          </div>
        </div>

        <div>
          <Label className="mb-2 block text-xs uppercase tracking-wide text-text-secondary">
            Minimum rating: {filters.minRating || "Any"}
          </Label>
          <input
            type="range"
            min={0}
            max={5}
            step={0.5}
            value={filters.minRating}
            onChange={(e) => set({ minRating: parseFloat(e.target.value) })}
            className="w-full accent-accent"
          />
        </div>

        <div>
          <Label className="mb-2 block text-xs uppercase tracking-wide text-text-secondary">Entry</Label>
          <div className="flex gap-2">
            {[
              { v: null, l: "All" },
              { v: true, l: "Free" },
              { v: false, l: "Paid" },
            ].map(({ v, l }) => (
              <button
                key={l}
                type="button"
                onClick={() => set({ freeOnly: v })}
                className={cn(
                  "flex-1 rounded-[10px] border py-1.5 text-xs font-medium",
                  filters.freeOnly === v
                    ? "border-accent bg-accent/10 text-accent"
                    : "border-border text-text-secondary"
                )}
              >
                {l}
              </button>
            ))}
          </div>
        </div>

        <div>
          <Label className="mb-2 block text-xs uppercase tracking-wide text-text-secondary">Best visit time</Label>
          <div className="flex flex-wrap gap-2">
            {VISIT_TIMES.map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => set({ bestVisitTime: filters.bestVisitTime === t.id ? null : t.id })}
                className={cn(
                  "rounded-full px-3 py-1 text-xs",
                  filters.bestVisitTime === t.id
                    ? "bg-primary text-white"
                    : "bg-background text-text-secondary"
                )}
              >
                {t.label}
              </button>
            ))}
          </div>
        </div>

        <div>
          <Label className="mb-2 block text-xs uppercase tracking-wide text-text-secondary">
            Distance: {filters.radiusKm} km
          </Label>
          <input
            type="range"
            min={5}
            max={100}
            step={5}
            value={filters.radiusKm}
            onChange={(e) => set({ radiusKm: parseInt(e.target.value, 10) })}
            className="w-full accent-primary"
          />
        </div>
      </div>
    </aside>
  );
}
