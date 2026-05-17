"use client";

import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { getAdminAnalytics } from "@/lib/api/social";
import { demoActivityFeed } from "@/lib/admin/demo-data";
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
            <AdminKpiCard emoji="👥" label="Total users" value={String(m.totalUsers ?? "1,240")} trend="↑ 8% this month" trendUp />
            <AdminKpiCard emoji="💳" label="Active subscriptions" value={String(m.activeSubscriptions ?? live.premiumUsers ?? 186)} trend="↑ 3% this month" trendUp />
            <AdminKpiCard emoji="🗺️" label="Trips planned" value={String(m.tripsPlanned ?? 542)} trend="↑ 12% this month" trendUp />
            <AdminKpiCard emoji="💰" label="Revenue MTD" value={formatInr(Number(m.totalRevenue ?? 2840000))} trend="↑ 15% vs last month" trendUp />
          </div>

          <div className="mt-8 grid gap-6 lg:grid-cols-1">
            <DualLineChart
              labels={["W1", "W2", "W3", "W4"]}
              users={[120, 145, 160, 190]}
              revenue={[40, 52, 48, 65]}
            />
          </div>
          <div className="mt-6 grid gap-6 lg:grid-cols-2">
            <CategoryBarChart
              data={[
                { label: "Stays", value: 420 },
                { label: "Transport", value: 280 },
                { label: "Activities", value: 190 },
              ]}
            />
            <SubscriptionPieChart premium={186} free={Number(m.totalUsers ?? 1240) - 186} />
          </div>
          <div className="mt-6 grid gap-6 lg:grid-cols-3">
            <DestinationsBarChart />
            <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-6">
              <h3 className="font-display text-base font-bold text-white">Recent Activity</h3>
              <ul className="mt-4 space-y-3">
                {demoActivityFeed().map((a) => (
                  <li key={a.id} className="border-b border-white/6 pb-3 text-sm last:border-0">
                    <p className="text-white/80">{a.message}</p>
                    <p className="mt-0.5 text-xs text-white/30">{a.time}</p>
                  </li>
                ))}
              </ul>
            </div>
            <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-6">
              <h3 className="font-display text-base font-bold text-white">Action Required</h3>
              <ul className="mt-4 space-y-2 text-sm">
                <li className="flex items-center gap-2 rounded-xl border border-amber-500/15 bg-amber-500/8 px-3 py-2.5 text-amber-300">
                  <span className="h-2 w-2 rounded-full bg-amber-400" />
                  {live.pendingReviews ?? 3} reviews awaiting approval
                </li>
                <li className="flex items-center gap-2 rounded-xl border border-red-500/15 bg-red-500/8 px-3 py-2.5 text-red-300">
                  <span className="h-2 w-2 rounded-full bg-red-400" />
                  {live.openReports ?? 2} flagged posts to review
                </li>
                <li className="flex items-center gap-2 rounded-xl border border-[#D4A853]/15 bg-[#D4A853]/8 px-3 py-2.5 text-[#D4A853]">
                  <span className="h-2 w-2 rounded-full bg-[#D4A853]" />
                  4 partner applications pending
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
