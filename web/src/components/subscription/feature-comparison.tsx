"use client";

import { Check, Lock } from "lucide-react";
import { PLAN_FEATURES } from "@/lib/constants/subscription";
import { cn } from "@/lib/utils";

export function FeatureComparison() {
  return (
    <div className="overflow-hidden rounded-[14px] border border-border bg-surface">
      <div className="grid grid-cols-[1fr_100px_100px] gap-2 border-b border-border bg-background px-4 py-3 text-xs font-medium uppercase tracking-wide text-text-secondary sm:grid-cols-[1fr_120px_120px] sm:px-6">
        <span>Feature</span>
        <span className="text-center">Free</span>
        <span className="text-center text-accent">Premium</span>
      </div>
      {PLAN_FEATURES.map((f, i) => {
        const Icon = f.icon;
        return (
          <div
            key={f.id}
            className={cn(
              "grid grid-cols-[1fr_100px_100px] items-center gap-2 px-4 py-4 sm:grid-cols-[1fr_120px_120px] sm:px-6",
              i % 2 === 0 ? "bg-surface" : "bg-background/50"
            )}
          >
            <div className="flex gap-3">
              <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-primary/8">
                <Icon className="h-4 w-4 text-primary" strokeWidth={1.75} />
              </span>
              <div>
                <p className="font-medium text-primary">{f.name}</p>
                <p className="text-xs text-text-secondary">{f.description}</p>
              </div>
            </div>
            <div className="flex justify-center">
              {f.free === true ? (
                <Check className="h-5 w-5 text-success" />
              ) : f.free === "limited" ? (
                <span className="text-xs text-text-secondary">Limited</span>
              ) : (
                <Lock className="h-4 w-4 text-text-secondary/50" />
              )}
            </div>
            <div className="flex justify-center">
              <Check className="h-5 w-5 text-accent" />
            </div>
          </div>
        );
      })}
    </div>
  );
}
