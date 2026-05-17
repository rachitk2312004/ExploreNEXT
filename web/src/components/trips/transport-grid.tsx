"use client";

import { TRANSPORT_OPTIONS } from "@/lib/constants/trip-transport";
import type { TransportType } from "@/lib/api/trips";
import { cn } from "@/lib/utils";

interface TransportGridProps {
  selected: TransportType[];
  onChange: (types: TransportType[]) => void;
}

export function TransportGrid({ selected, onChange }: TransportGridProps) {
  const toggle = (t: TransportType) => {
    onChange(
      selected.includes(t) ? selected.filter((x) => x !== t) : [...selected, t]
    );
  };

  return (
    <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
      {TRANSPORT_OPTIONS.map((opt) => {
        const active = selected.includes(opt.value);
        return (
          <button
            key={opt.value}
            type="button"
            onClick={() => toggle(opt.value)}
            className={cn(
              "rounded-[14px] border-2 p-5 text-left transition-all duration-[250ms]",
              active
                ? "border-accent bg-accent/10 shadow-md ring-2 ring-accent/20"
                : "border-border bg-surface hover:border-primary/30"
            )}
          >
            <span className="text-3xl">{opt.emoji}</span>
            <p className="mt-2 font-semibold text-primary">{opt.label}</p>
            <p className="mt-1 text-xs text-text-secondary">{opt.costRange}</p>
          </button>
        );
      })}
    </div>
  );
}
