"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { RevenueChart } from "@/components/partner/revenue-chart";
import { KpiCard } from "@/components/partner/kpi-card";
import { getPartnerAnalytics } from "@/lib/api/partner";
import { formatInr } from "@/lib/trips/format";
import { BarChart3, TrendingUp, Users, DollarSign } from "lucide-react";

export default function PartnerAnalyticsPage() {
  const { data, isLoading, isError } = useQuery({
    queryKey: ["partner-analytics-full"],
    queryFn: () => getPartnerAnalytics(),
  });

  const a = data?.data;

  return (
    <div className="mx-auto max-w-5xl pb-10">
      <Link href="/partner/dashboard" className="text-sm link-accent">
        ← Dashboard
      </Link>
      <h1 className="mt-4 font-display text-2xl font-semibold text-primary">Analytics</h1>
      {isLoading && <p className="mt-8 text-text-secondary">Loading analytics…</p>}
      {isError && <p className="mt-8 text-danger">Failed to load analytics.</p>}
      {a && (
        <>
          <div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <KpiCard label="Monthly revenue" value={formatInr(Number(a.monthlyRevenue))} icon={DollarSign} />
            <KpiCard
              label="Revenue change"
              value={`${a.revenueChangePercent >= 0 ? "+" : ""}${a.revenueChangePercent.toFixed(1)}%`}
              icon={TrendingUp}
            />
            <KpiCard label="Avg booking value" value={formatInr(Number(a.averageBookingValue))} icon={BarChart3} />
            <KpiCard label="Conversion rate" value={`${(a.conversionRate * 100).toFixed(1)}%`} icon={Users} />
          </div>
          <div className="mt-10">
            <h2 className="mb-4 font-display text-lg font-semibold text-primary">Booking trends</h2>
            <RevenueChart
              trends={(a.bookingTrends ?? []).map((t) => ({
                periodStart: t.periodStart,
                revenue: Number(t.revenue),
              }))}
            />
          </div>
          <div className="mt-10">
            <h2 className="mb-4 font-display text-lg font-semibold text-primary">Popular listings</h2>
            <ul className="space-y-2">
              {a.popularListings?.length ? (
                a.popularListings.map((l) => (
                  <li key={l.inventoryId} className="flex justify-between rounded-lg border border-border bg-surface/50 px-4 py-3 text-sm">
                    <span className="font-medium text-primary">{l.name}</span>
                    <span className="text-text-secondary">
                      {l.bookingCount} bookings · {formatInr(Number(l.revenue))}
                    </span>
                  </li>
                ))
              ) : (
                <li className="text-text-secondary">No booking data in this period.</li>
              )}
            </ul>
          </div>
          <div className="mt-10">
            <h2 className="mb-4 font-display text-lg font-semibold text-primary">Revenue by listing</h2>
            <ul className="space-y-2">
              {Object.entries(a.revenueByListing ?? {}).map(([name, rev]) => (
                <li key={name} className="flex justify-between rounded-lg border border-border px-4 py-2 text-sm">
                  <span>{name}</span>
                  <span className="font-mono-data">{formatInr(Number(rev))}</span>
                </li>
              ))}
            </ul>
          </div>
        </>
      )}
    </div>
  );
}
