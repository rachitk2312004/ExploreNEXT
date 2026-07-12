"use client";

import { cn } from "@/lib/utils";

export function DualLineChart({
  labels,
  users,
  revenue,
}: {
  labels: string[];
  users: number[];
  revenue: number[];
}) {
  if (!users.length || !revenue.length) {
    return (
      <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-6">
        <h3 className="font-display text-base font-bold text-white">User Growth & Revenue</h3>
        <p className="mt-4 text-sm text-white/40">Chart data unavailable.</p>
      </div>
    );
  }
  const maxU = Math.max(...users, 1);
  const maxR = Math.max(...revenue, 1);
  const ptsU = users.map((v, i) => `${(i / Math.max(users.length - 1, 1)) * 100},${100 - (v / maxU) * 85}`).join(" ");
  const ptsR = revenue.map((v, i) => `${(i / Math.max(revenue.length - 1, 1)) * 100},${100 - (v / maxR) * 85}`).join(" ");

  return (
    <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-6">
      <h3 className="font-display text-base font-bold text-white">User Growth & Revenue</h3>
      <p className="text-xs text-white/35">{labels.join(" · ")}</p>
      <svg viewBox="0 0 100 100" className="mt-4 h-48 w-full" preserveAspectRatio="none">
        <polyline fill="none" stroke="var(--color-primary)" strokeWidth="1.5" vectorEffect="non-scaling-stroke" points={ptsU} />
        <polyline fill="none" stroke="var(--color-accent)" strokeWidth="1.5" vectorEffect="non-scaling-stroke" points={ptsR} />
      </svg>
      <div className="mt-2 flex gap-4 text-xs text-white/40">
        <span className="flex items-center gap-1"><span className="h-2 w-2 rounded-full bg-[#D4A853]" /> Users</span>
        <span className="flex items-center gap-1"><span className="h-2 w-2 rounded-full bg-[#E8614D]" /> Revenue</span>
      </div>
    </div>
  );
}

export function CategoryBarChart({ data }: { data: { label: string; value: number }[] }) {
  if (!data.length) {
    return (
      <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-6">
        <h3 className="font-display text-base font-bold text-white">Bookings by Category</h3>
        <p className="mt-4 text-sm text-white/40">No category data.</p>
      </div>
    );
  }
  const max = Math.max(...data.map((d) => d.value), 1);
  return (
    <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-6">
      <h3 className="font-display text-base font-bold text-white">Bookings by Category</h3>
      <ul className="mt-4 space-y-3">
        {data.map((d) => (
          <li key={d.label}>
            <div className="mb-1.5 flex justify-between text-xs">
              <span className="text-white/50">{d.label}</span>
              <span className="font-mono-data font-semibold text-[#D4A853]">{d.value}</span>
            </div>
            <div className="h-1.5 overflow-hidden rounded-full bg-white/8">
              <div
                className="h-full rounded-full bg-gradient-to-r from-[#D4A853] to-[#E8614D]"
                style={{ width: `${(d.value / max) * 100}%` }}
                title={`${d.value} bookings`}
              />
            </div>
          </li>
        ))}
      </ul>
    </div>
  );
}

export function SubscriptionPieChart({ premium, free }: { premium: number; free: number }) {
  const total = premium + free || 1;
  const pct = Math.round((premium / total) * 100);
  return (
    <div className="flex flex-col items-center rounded-2xl border border-white/6 bg-[#111827]/60 p-6">
      <h3 className="w-full font-display text-base font-bold text-white">Subscription Mix</h3>
      <div
        className="mt-6 h-32 w-32 rounded-full"
        style={{
          background: `conic-gradient(#D4A853 0 ${pct}%, rgba(255,255,255,0.06) ${pct}% 100%)`,
        }}
        title={`Premium ${pct}%`}
      />
      <p className="mt-4 text-sm text-white/50">
        <span className="font-semibold text-[#D4A853]">{premium}</span> pro ·{" "}
        <span className="font-semibold text-white/60">{free}</span> free
      </p>
    </div>
  );
}

export function DestinationsBarChart({
  data = [],
}: {
  data?: { name: string; trips: number }[];
}) {
  if (!data.length) {
    return (
      <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-6 lg:col-span-2">
        <h3 className="font-display text-base font-bold text-white">Top Destinations by Trips</h3>
        <p className="mt-4 text-sm text-white/40">No destination data.</p>
      </div>
    );
  }
  const max = Math.max(...data.map((d) => d.trips), 1);
  return (
    <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-6 lg:col-span-2">
      <h3 className="font-display text-base font-bold text-white">Top Destinations by Trips</h3>
      <ul className="mt-4 space-y-2.5">
        {data.map((d, i) => (
          <li key={d.name} className="flex items-center gap-3">
            <span className="w-5 text-xs font-mono-data font-bold text-white/25">{i + 1}</span>
            <span className="w-28 shrink-0 text-sm text-white/70">{d.name}</span>
            <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-white/8">
              <div
                className="h-full rounded-full bg-[#D4A853]"
                style={{ width: `${(d.trips / max) * 100}%` }}
                title={`${d.trips} trips`}
              />
            </div>
            <span className="w-12 text-right font-mono-data text-xs font-semibold text-[#D4A853]">{d.trips}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}

export function AdminKpiCard({
  emoji,
  label,
  value,
  trend,
  trendUp,
}: {
  emoji: string;
  label: string;
  value: string;
  trend?: string;
  trendUp?: boolean;
}) {
  return (
    <article className="kpi-card">
      <span className="text-2xl">{emoji}</span>
      <p className="mt-3 text-xs font-semibold uppercase tracking-wide text-white/35">{label}</p>
      <p className="mt-1 font-mono-data text-2xl font-bold text-white">{value}</p>
      {trend && (
        <p className={cn("mt-1.5 text-xs font-semibold", trendUp ? "text-emerald-400" : "text-red-400")}>
          {trend}
        </p>
      )}
    </article>
  );
}
