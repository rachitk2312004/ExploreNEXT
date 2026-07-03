"use client";

import { cn } from "@/lib/utils";

const PERIODS = [
  { id: "7_DAYS", label: "7d" },
  { id: "30_DAYS", label: "30d" },
  { id: "6_MONTHS", label: "6m" },
  { id: "1_YEAR", label: "1y" },
] as const;

export function RevenueChart({
  trends,
  period,
  onPeriodChange,
}: {
  trends: { periodStart: string; revenue: number }[];
  period?: string;
  onPeriodChange?: (p: string) => void;
}) {
  const max = Math.max(...trends.map((t) => Number(t.revenue)), 1);
  const points = trends.map((t, i) => {
    const x = trends.length > 1 ? (i / (trends.length - 1)) * 100 : 50;
    const y = 100 - (Number(t.revenue) / max) * 85;
    return `${x},${y}`;
  });

  return (
    <div className="card-tactile p-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-display text-lg font-semibold text-primary">Revenue</h2>
        {onPeriodChange && (
          <div className="flex gap-1 rounded-full bg-background p-1">
            {PERIODS.map((p) => (
              <button
                key={p.id}
                type="button"
                onClick={() => onPeriodChange(p.id)}
                className={cn(
                  "rounded-full px-3 py-1 text-xs font-medium transition-colors",
                  period === p.id ? "bg-primary text-white" : "text-text-secondary hover:text-primary"
                )}
              >
                {p.label}
              </button>
            ))}
          </div>
        )}
      </div>
      <div className="mt-6 h-40">
        {trends.length > 0 ? (
          <svg viewBox="0 0 100 100" className="h-full w-full" preserveAspectRatio="none">
            <defs>
              <linearGradient id="revFill" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stopColor="var(--color-accent)" stopOpacity="0.35" />
                <stop offset="100%" stopColor="var(--color-accent)" stopOpacity="0" />
              </linearGradient>
            </defs>
            <polygon
              fill="url(#revFill)"
              points={`0,100 ${points.join(" ")} 100,100`}
            />
            <polyline
              fill="none"
              stroke="var(--color-accent)"
              strokeWidth="2"
              vectorEffect="non-scaling-stroke"
              points={points.join(" ")}
            />
          </svg>
        ) : (
          <p className="flex h-full items-center justify-center text-sm text-text-secondary">
            No revenue data for this period
          </p>
        )}
      </div>
    </div>
  );
}
