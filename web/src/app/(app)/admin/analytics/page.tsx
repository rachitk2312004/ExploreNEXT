"use client";

import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { getAdminAnalytics } from "@/lib/api/social";
import {
  AdminKpiCard,
  DualLineChart,
  CategoryBarChart,
  SubscriptionPieChart,
  DestinationsBarChart,
} from "@/components/admin/admin-charts";
import { formatInr } from "@/lib/trips/format";
import { cn } from "@/lib/utils";

const PERIODS = [
  { value: "DAYS_7", label: "7D" },
  { value: "DAYS_30", label: "1M" },
  { value: "MONTHS_6", label: "6M" },
  { value: "YEAR_1", label: "1Y" },
  { value: "ALL", label: "All Time" },
];

export default function AdminAnalyticsPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const [period, setPeriod] = useState("DAYS_30");
  const [tick, setTick] = useState(0);

  const { data, isLoading, refetch } = useQuery({
    queryKey: ["admin-analytics", period, tick],
    queryFn: () => getAdminAnalytics(period),
    enabled: isAdmin,
    refetchInterval: 60_000,
  });

  useEffect(() => {
    const t = setInterval(() => setTick((x) => x + 1), 60_000);
    return () => clearInterval(t);
  }, []);

  if (!isAdmin) return <p className="text-danger">Admin access required</p>;

  const m = data?.data?.metrics ?? {};
  const live = data?.data?.liveCounts ?? {};

  return (
    <div>
      <div className="mb-6 flex flex-wrap items-start justify-between gap-4">
        <div>
          <p className="font-mono-data text-xs font-semibold uppercase tracking-[0.2em] text-red-400">
            Platform Control Center
          </p>
          <h1 className="mt-1 font-display text-3xl font-bold text-white">
            ExploreNEXT Control Center
          </h1>
          <p className="mt-1 text-sm text-white/40">Real-time platform analytics and management</p>
        </div>
        <div className="flex flex-wrap gap-2">
          {PERIODS.map((p) => (
            <button
              key={p.value}
              type="button"
              onClick={() => setPeriod(p.value)}
              className={cn(
                "rounded-lg px-4 py-1.5 text-sm font-semibold transition-all",
                period === p.value
                  ? "bg-[#D4A853] text-[#0A0E1A]"
                  : "bg-white/5 text-white/40 hover:bg-white/10 hover:text-white"
              )}
            >
              {p.label}
            </button>
          ))}
        </div>
      </div>

      {isLoading ? (
        <p className="mt-12 text-text-secondary">Loading…</p>
      ) : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <AdminKpiCard emoji="👥" label="Total users" value={m.totalUsers != null ? String(m.totalUsers) : "—"} />
            <AdminKpiCard emoji="💳" label="Active subscriptions" value={m.activeSubscriptions != null ? String(m.activeSubscriptions) : (live.premiumUsers != null ? String(live.premiumUsers) : "—")} />
            <AdminKpiCard emoji="🗺️" label="Trips planned" value={m.tripsPlanned != null ? String(m.tripsPlanned) : "—"} />
            <AdminKpiCard emoji="💰" label="Revenue MTD" value={m.totalRevenue != null ? formatInr(Number(m.totalRevenue)) : "—"} />
          </div>

          <div className="mt-8 grid gap-6 lg:grid-cols-1">
            <DualLineChart
              labels={[]}
              users={[]}
              revenue={[]}
            />
          </div>
          <div className="mt-6 grid gap-6 lg:grid-cols-2">
            <CategoryBarChart data={[]} />
            <SubscriptionPieChart
              premium={Number(m.activeSubscriptions ?? live.premiumUsers ?? 0)}
              free={Math.max(0, Number(m.totalUsers ?? 0) - Number(m.activeSubscriptions ?? live.premiumUsers ?? 0))}
            />
          </div>
          <div className="mt-6 grid gap-6 lg:grid-cols-3">
            <DestinationsBarChart data={[]} />
            <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-6">
              <h3 className="font-display text-base font-bold text-white">Recent Activity</h3>
              <p className="mt-4 text-sm text-white/40">Activity feed unavailable.</p>
            </div>
            <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-6">
              <h3 className="font-display text-base font-bold text-white">Action Required</h3>
              <ul className="mt-4 space-y-2 text-sm">
                <li className="flex items-center gap-2 rounded-xl border border-amber-500/15 bg-amber-500/8 px-3 py-2.5 text-amber-300">
                  <span className="h-2 w-2 rounded-full bg-amber-400" />
                  {live.pendingReviews != null ? `${live.pendingReviews} reviews awaiting approval` : "Review queue unavailable"}
                </li>
                <li className="flex items-center gap-2 rounded-xl border border-red-500/15 bg-red-500/8 px-3 py-2.5 text-red-300">
                  <span className="h-2 w-2 rounded-full bg-red-400" />
                  {live.openReports != null ? `${live.openReports} flagged posts to review` : "Reports queue unavailable"}
                </li>
                <li className="flex items-center gap-2 rounded-xl border border-[#D4A853]/15 bg-[#D4A853]/8 px-3 py-2.5 text-[#D4A853]">
                  <span className="h-2 w-2 rounded-full bg-[#D4A853]" />
                  Partner applications: check Partners tab
                </li>
              </ul>
              <button
                type="button"
                className="mt-4 text-xs font-semibold text-[#D4A853] hover:underline"
                onClick={() => refetch()}
              >
                Refresh data ↻
              </button>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
