"use client";

import { cn } from "@/lib/utils";

const STAGES = [
  { key: "submitted", label: "Submitted" },
  { key: "review", label: "Under Review" },
  { key: "approved", label: "Approved" },
] as const;

export function PartnerStatusTracker({ status }: { status: string }) {
  const stageIndex =
    status === "APPROVED" ? 2 : status === "REJECTED" ? 1 : status === "PENDING" ? 1 : 0;

  return (
    <div className="card-tactile p-8 text-center">
      <h2 className="font-display text-2xl font-semibold text-primary">Application submitted</h2>
      <p className="mt-2 text-text-secondary">Estimated review time: 2–3 business days</p>
      <ol className="mx-auto mt-10 flex max-w-md items-center justify-between">
        {STAGES.map((s, i) => {
          const done = i < stageIndex;
          const active = i === stageIndex;
          return (
            <li key={s.key} className="flex flex-1 flex-col items-center">
              <span
                className={cn(
                  "flex h-10 w-10 items-center justify-center rounded-full text-sm font-bold",
                  done || active ? "bg-accent text-white" : "border-2 border-border bg-background text-text-secondary"
                )}
              >
                {done ? "✓" : active ? "●" : "○"}
              </span>
              <p className={cn("mt-2 text-xs font-medium", active ? "text-primary" : "text-text-secondary")}>
                {s.label}
              </p>
              {i < STAGES.length - 1 && (
                <span
                  className={cn(
                    "absolute hidden h-0.5 w-full max-w-[80px] translate-x-1/2 bg-border sm:block",
                    done && "bg-accent"
                  )}
                  aria-hidden
                />
              )}
            </li>
          );
        })}
      </ol>
    </div>
  );
}
