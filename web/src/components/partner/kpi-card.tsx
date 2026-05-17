"use client";

import { TrendingUp, TrendingDown } from "lucide-react";
import { cn } from "@/lib/utils";

function Sparkline({ values }: { values: number[] }) {
  const max = Math.max(...values, 1);
  const h = 32;
  const w = 80;
  const points = values
    .map((v, i) => {
      const x = (i / Math.max(values.length - 1, 1)) * w;
      const y = h - (v / max) * h;
      return `${x},${y}`;
    })
    .join(" ");
  return (
    <svg width={w} height={h} className="text-accent" aria-hidden>
      <polyline fill="none" stroke="currentColor" strokeWidth="2" points={points} />
    </svg>
  );
}

export function KpiCard({
  label,
  value,
  trend,
  trendUp,
  spark,
}: {
  label: string;
  value: string;
  trend?: string;
  trendUp?: boolean;
  spark?: number[];
}) {
  return (
    <article className="card-tactile p-5">
      <p className="text-sm text-text-secondary">{label}</p>
      <p className="mt-1 font-display text-2xl font-semibold text-primary">{value}</p>
      {trend && (
        <p
          className={cn(
            "mt-2 flex items-center gap-1 text-xs font-medium",
            trendUp ? "text-success" : "text-danger"
          )}
        >
          {trendUp ? <TrendingUp className="h-3.5 w-3.5" /> : <TrendingDown className="h-3.5 w-3.5" />}
          {trend}
        </p>
      )}
      {spark && spark.length > 0 && (
        <div className="mt-3 opacity-80">
          <Sparkline values={spark} />
        </div>
      )}
    </article>
  );
}
