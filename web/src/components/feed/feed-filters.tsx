"use client";

import type { FeedMode } from "@/lib/api/social";
import { cn } from "@/lib/utils";

const FILTERS: { id: FeedMode; label: string }[] = [
  { id: "following", label: "Following" },
  { id: "trending", label: "Trending" },
  { id: "nearby", label: "Nearby" },
  { id: "latest", label: "Latest" },
];

export function FeedFilters({ value, onChange }: { value: FeedMode; onChange: (m: FeedMode) => void }) {
  return (
    <div className="flex gap-2 overflow-x-auto pb-1 [-ms-overflow-style:none] [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
      {FILTERS.map((f) => (
        <button
          key={f.id}
          type="button"
          onClick={() => onChange(f.id)}
          className={cn(
            "shrink-0 rounded-full px-4 py-2 text-sm font-medium transition-all",
            value === f.id ? "bg-primary text-white" : "bg-surface text-text-secondary hover:text-primary"
          )}
        >
          {f.label}
        </button>
      ))}
    </div>
  );
}
