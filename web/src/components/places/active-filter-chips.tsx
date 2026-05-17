"use client";

import { X } from "lucide-react";
import { getCategoryUi } from "@/lib/constants/place-categories";

interface ActiveFilterChipsProps {
  city: string;
  categories: string[];
  onRemoveCategory: (slug: string) => void;
  onClearCity?: () => void;
  count?: number;
}

export function ActiveFilterChips({
  city,
  categories,
  onRemoveCategory,
  count,
}: ActiveFilterChipsProps) {
  if (!city && categories.length === 0) return null;

  return (
    <div className="mb-6 space-y-3">
      {count != null && (
        <p className="font-mono-data text-sm text-text-secondary">
          <span className="font-semibold text-primary">{count}</span> places found matching your interests
        </p>
      )}
      <div className="flex flex-wrap gap-2">
        {city && (
          <span className="inline-flex items-center gap-1 rounded-full border border-border bg-surface px-3 py-1 text-sm">
            📍 {city}
          </span>
        )}
        {categories.map((slug) => {
          const ui = getCategoryUi(slug);
          return (
            <button
              key={slug}
              type="button"
              onClick={() => onRemoveCategory(slug)}
              className="inline-flex items-center gap-1.5 rounded-full border border-accent/40 bg-accent/10 px-3 py-1 text-sm text-primary"
            >
              {ui.emoji} {ui.label}
              <X className="h-3.5 w-3.5" />
            </button>
          );
        })}
      </div>
    </div>
  );
}
