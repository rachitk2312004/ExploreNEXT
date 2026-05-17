"use client";

import { ONBOARD_STEPS } from "@/lib/constants/partner";
import { cn } from "@/lib/utils";

export function PartnerWizardProgress({ step }: { step: number }) {
  const pct = ((step + 1) / ONBOARD_STEPS.length) * 100;

  return (
    <div className="border-b border-border bg-surface/80 backdrop-blur-md">
      <div className="mx-auto max-w-3xl px-4 py-4">
        <p className="font-mono-data text-xs text-text-secondary">
          Step {step + 1} of {ONBOARD_STEPS.length}
        </p>
        <div className="mt-2 h-1.5 overflow-hidden rounded-full bg-border">
          <div
            className="h-full rounded-full bg-accent transition-all duration-500"
            style={{ width: `${pct}%` }}
          />
        </div>
        <div className="mt-3 hidden justify-between sm:flex">
          {ONBOARD_STEPS.map((label, i) => (
            <span
              key={label}
              className={cn("text-xs font-medium", i <= step ? "text-primary" : "text-text-secondary")}
            >
              {label}
            </span>
          ))}
        </div>
      </div>
    </div>
  );
}
