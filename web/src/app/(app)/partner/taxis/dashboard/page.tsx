"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { formatInr } from "@/lib/trips/format";
import { taxiDashboard, RIDE_STATUS_LABEL, type TaxiDashboard } from "@/lib/api/taxis";
import { ArrowLeft, Car, Percent, Star, TrendingUp, Users, Zap } from "lucide-react";

function Kpi({
  label,
  value,
  hint,
  icon: Icon,
}: {
  label: string;
  value: string;
  hint?: string;
  icon: React.ElementType;
}) {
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

function TrendChart({ series }: { series: TaxiDashboard["revenueSeries"] }) {
  if (!series || series.length === 0) {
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
              <div
                className="w-full rounded-t-md bg-gradient-to-t from-blue-500/40 to-blue-400"
                style={{ height: `${Math.max(h, 2)}%` }}
                title={`${formatInr(Number(s.revenue))} · ${s.trips} trip(s)`}
              />
            </div>
            <span className="text-[10px] text-text-muted">{s.label}</span>
          </div>
        );
      })}
    </div>
  );
}

export default function TaxiDashboardPage() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const { data, isLoading, isError } = useQuery({
    queryKey: ["taxi-dashboard"],
    queryFn: () => taxiDashboard(),
    enabled: isAuthenticated,
  });

  const d = data?.data;

  if (isLoading) return <p className="p-6 text-text-secondary">Loading dashboard…</p>;
  if (isError || !d)
    return (
      <div className="p-6">
        <p className="text-text-secondary">No taxi data available yet. Register an operator to see analytics.</p>
        <Link href="/partner/taxis" className="mt-3 inline-block link-accent">
          ← My taxis
        </Link>
      </div>
    );

  return (
    <div className="mx-auto max-w-6xl pb-12">
      <Link href="/partner/taxis" className="flex items-center gap-1 text-sm link-accent">
        <ArrowLeft className="h-4 w-4" /> My taxis
      </Link>
      <h1 className="mt-3 font-display text-2xl font-semibold text-primary">Taxi performance</h1>
      <p className="text-text-secondary">Live metrics across all your operators and fleets.</p>

      <div className="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Kpi label="Revenue (all time)" value={formatInr(Number(d.revenue))} icon={TrendingUp} hint={`${d.completedTrips} completed`} />
        <Kpi label="Revenue today" value={formatInr(Number(d.revenueToday))} icon={TrendingUp} hint={`${d.tripsToday} trips today`} />
        <Kpi label="Vehicle utilization" value={`${d.vehicleUtilization.toFixed(1)}%`} icon={Car} hint={`${d.activeVehicles} active`} />
        <Kpi label="Driver utilization" value={`${d.driverUtilization.toFixed(1)}%`} icon={Users} hint={`${d.availableDrivers} available`} />
        <Kpi label="In progress" value={String(d.inProgressTrips)} icon={Zap} />
        <Kpi label="Upcoming trips" value={String(d.upcomingTrips)} icon={Car} />
        <Kpi label="Cancellation rate" value={`${d.cancellationRate.toFixed(1)}%`} icon={Percent} hint={`${d.cancelledTrips} cancelled`} />
        <Kpi
          label="Average rating"
          value={d.averageRating != null ? d.averageRating.toFixed(1) : "—"}
          icon={Star}
          hint={`${d.reviewCount} reviews`}
        />
      </div>

      <div className="mt-8 grid gap-6 lg:grid-cols-3">
        <div className="rounded-2xl border border-white/10 bg-white/5 p-5 lg:col-span-2">
          <h2 className="font-semibold text-text-primary">Revenue trend</h2>
          <div className="mt-4">
            <TrendChart series={d.revenueSeries} />
          </div>
        </div>

        <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-text-primary">Recent reviews</h2>
          {d.recentReviews.length === 0 ? (
            <p className="mt-4 text-sm text-text-secondary">No reviews yet.</p>
          ) : (
            <ul className="mt-4 space-y-3">
              {d.recentReviews.map((r) => (
                <li key={r.id} className="text-sm">
                  <span className="font-medium text-amber-300">{r.rating}★</span>
                  {r.comment && <p className="mt-0.5 line-clamp-2 text-text-secondary">{r.comment}</p>}
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>

      <div className="mt-8 rounded-2xl border border-white/10 bg-white/5 p-5">
        <h2 className="font-semibold text-text-primary">Upcoming trips</h2>
        {d.upcoming.length === 0 ? (
          <p className="mt-4 text-sm text-text-secondary">No upcoming trips scheduled.</p>
        ) : (
          <div className="mt-4 space-y-3">
            {d.upcoming.map((trip) => (
              <div key={trip.id} className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm">
                <div>
                  <p className="font-medium text-text-primary">{trip.pickupAddress}</p>
                  <p className="text-xs text-text-secondary">
                    {new Date(trip.scheduledAt).toLocaleString()} · {formatInr(trip.totalAmount)}
                  </p>
                </div>
                <span className="text-xs text-text-muted">{RIDE_STATUS_LABEL[trip.status]}</span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
