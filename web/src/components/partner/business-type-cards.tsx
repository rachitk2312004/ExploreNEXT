"use client";

import { Check } from "lucide-react";
import { PARTNER_TYPE_OPTIONS } from "@/lib/constants/partner";
import type { PartnerType } from "@/lib/api/bookings";
import { cn } from "@/lib/utils";

export function BusinessTypeCards({
  value,
  onChange,
}: {
  value: PartnerType;
  onChange: (v: PartnerType) => void;
}) {
  return (
    <div className="grid gap-3 sm:grid-cols-2">
      {PARTNER_TYPE_OPTIONS.map((opt) => {
        const selected = value === opt.value;
        return (
          <button
            key={opt.value}
            type="button"
            onClick={() => onChange(opt.value)}
            className={cn(
              "relative rounded-[14px] border-2 p-5 text-left transition-all duration-[250ms]",
              selected
                ? "border-accent bg-accent/8 shadow-[var(--shadow-tactile)]"
                : "border-border bg-surface hover:border-primary/20"
            )}
          >
            {selected && (
              <span className="absolute right-3 top-3 flex h-6 w-6 items-center justify-center rounded-full bg-accent text-white">
                <Check className="h-4 w-4" />
              </span>
            )}
            <span className="text-3xl">{opt.emoji}</span>
            <p className="mt-2 font-semibold text-primary">{opt.label}</p>
            <p className="text-sm text-text-secondary">{opt.desc}</p>
          </button>
        );
      })}
    </div>
  );
}
