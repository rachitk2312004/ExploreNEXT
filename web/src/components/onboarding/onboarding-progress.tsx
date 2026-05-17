"use client";

import { cn } from "@/lib/utils";

const STEPS = ["Personal", "Verify ID", "Preferences", "Plan"];

export function OnboardingProgress({ step }: { step: number }) {
  const pct = ((step + 1) / STEPS.length) * 100;

  return (
    <div className="mb-8">
      <p className="mb-3 text-center text-sm font-medium text-primary sm:hidden">
        {STEPS[step]}
      </p>
      <div className="mb-3 hidden grid-cols-4 gap-2 sm:grid">
        {STEPS.map((label, i) => (
          <span
            key={label}
            className={cn(
              "truncate text-center text-xs font-medium",
              i <= step ? "text-primary" : "text-text-secondary"
            )}
          >
            {label}
          </span>
        ))}
      </div>
      <div className="h-1.5 overflow-hidden rounded-full bg-border">
        <div
          className="h-full rounded-full bg-accent transition-all duration-500 ease-out"
          style={{ width: `${pct}%` }}
        />
      </div>
      <p className="mt-2 text-center font-mono-data text-xs text-text-secondary">
        Step {step + 1} of {STEPS.length}
      </p>
    </div>
  );
}
