"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { formatInr } from "@/lib/trips/format";
import { bikeDashboard, type BikeDashboard } from "@/lib/api/bikes";
import { ArrowLeft, Bike, Percent, Star, TrendingUp } from "lucide-react";

function Kpi({ label, value, hint, icon: Icon }: { label: string; value: string; hint?: string; icon: React.ElementType }) {
  return (
    <div className="rounded-2xl border border-white/10 bg-white/5 p-4">
      <div className="flex items-center justify-between">
        <p className="text-xs text-text-secondary">{label}</p>
        <Icon className="h-4 w-4 text-text-muted" />
      </div>
      <p className="mt-2 text-2xl font-semibold text-text-primary">{value}</p>
      {hint && <p className="mt-0.5 text-[11px] text-text-muted">{hint}</p>}
    </div>
  );
}

function TrendChart({ series }: { series: BikeDashboard["revenueSeries"] }) {
  if (!series?.length) {
    return <p className="flex h-44 items-center justify-center text-sm text-text-secondary">No revenue data yet.</p>;
  }
  const maxRev = Math.max(...series.map((s) => Number(s.revenue)), 1);
  return (
    <div className="flex h-44 items-end gap-2">
      {series.map((s) => {
        const h = (Number(s.revenue) / maxRev) * 100;
        return (
          <div key={s.label} className="flex flex-1 flex-col items-center gap-1">
            <div className="flex w-full flex-1 items-end">
              <div className="w-full rounded-t-md bg-gradient-to-t from-emerald-500/40 to-emerald-400" style={{ height: `${Math.max(h, 2)}%` }} />
            </div>
            <span className="text-[10px] text-text-muted">{s.label}</span>
          </div>
        );
      })}
    </div>
  );
}

export default function BikeDashboardPage() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const { data, isLoading, isError } = useQuery({
    queryKey: ["bike-dashboard"],
    queryFn: () => bikeDashboard(),
    enabled: isAuthenticated,
  });

  const d = data?.data;

  if (isLoading) return <p className="p-6 text-text-secondary">Loading dashboard…</p>;
  if (isError || !d)
    return (
      <div className="p-6">
        <p className="text-text-secondary">No bike rental data yet.</p>
        <Link href="/partner/bikes" className="mt-3 inline-block link-accent">← My bikes</Link>
      </div>
    );

  return (
    <div className="mx-auto max-w-6xl pb-12">
      <Link href="/partner/bikes" className="flex items-center gap-1 text-sm link-accent">
        <ArrowLeft className="h-4 w-4" /> My bikes
      </Link>
      <h1 className="mt-3 font-display text-2xl font-semibold text-primary">Bike rental performance</h1>

      <div className="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Kpi label="Revenue" value={formatInr(Number(d.revenue))} icon={TrendingUp} hint={`${d.completedRentals} completed`} />
        <Kpi label="Today" value={formatInr(Number(d.revenueToday))} icon={TrendingUp} />
        <Kpi label="Utilization" value={`${d.utilizationPercent.toFixed(1)}%`} icon={Bike} />
        <Kpi label="Cancellation rate" value={`${d.cancellationRate.toFixed(1)}%`} icon={Percent} />
      </div>

      <div className="mt-6 grid gap-4 lg:grid-cols-2">
        <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-text-primary">Revenue trend</h2>
          <div className="mt-4"><TrendChart series={d.revenueSeries} /></div>
        </div>
        <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-text-primary">Operations</h2>
          <ul className="mt-4 space-y-2 text-sm text-text-secondary">
            <li>Active rentals: {d.activeRentals}</li>
            <li>Upcoming: {d.upcomingRentals}</li>
            <li>Late returns: {d.lateReturns}</li>
            <li>In maintenance: {d.maintenanceCount}</li>
            {typeof d.averageRating === "number" && (
              <li className="flex items-center gap-1"><Star className="h-4 w-4 text-amber-300" /> {d.averageRating.toFixed(1)} ({d.reviewCount} reviews)</li>
            )}
          </ul>
        </div>
      </div>

      {d.upcoming?.length > 0 && (
        <div className="mt-6 rounded-2xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-text-primary">Upcoming rentals</h2>
          <div className="mt-4 space-y-2">
            {d.upcoming.map((b) => (
              <div key={b.id} className="flex justify-between text-sm">
                <span className="text-text-primary">{b.bikeName}</span>
                <span className="text-text-secondary">{new Date(b.pickupAt).toLocaleString()}</span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
