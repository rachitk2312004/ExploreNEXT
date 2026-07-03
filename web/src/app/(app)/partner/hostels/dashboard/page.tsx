"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { formatInr } from "@/lib/trips/format";
import { hostelDashboard, type HostelDashboard } from "@/lib/api/hostels";
import { cn } from "@/lib/utils";
import { ArrowLeft, BedDouble, CalendarCheck, LogIn, LogOut, Percent, Star, TrendingUp } from "lucide-react";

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

function TrendChart({ series }: { series: HostelDashboard["revenueSeries"] }) {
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
                className="w-full rounded-t-md bg-gradient-to-t from-orange-500/40 to-orange-400"
                style={{ height: `${Math.max(h, 2)}%` }}
                title={`${formatInr(Number(s.revenue))} · ${s.bookings} booking(s)`}
              />
            </div>
            <span className="text-[10px] text-text-muted">{s.label}</span>
          </div>
        );
      })}
    </div>
  );
}

function UtilBar({ label, value, total, tone }: { label: string; value: number; total: number; tone: string }) {
  const pct = total > 0 ? (value / total) * 100 : 0;
  return (
    <div>
      <div className="flex justify-between text-xs text-text-secondary">
        <span>{label}</span>
        <span>{value}</span>
      </div>
      <div className="mt-1 h-2 overflow-hidden rounded-full bg-white/10">
        <div className={cn("h-full rounded-full", tone)} style={{ width: `${pct}%` }} />
      </div>
    </div>
  );
}

export default function HostelDashboardPage() {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const { data, isLoading, isError } = useQuery({
    queryKey: ["hostel-dashboard"],
    queryFn: () => hostelDashboard(),
    enabled: isAuthenticated,
  });

  const d = data?.data;

  if (isLoading) return <p className="p-6 text-text-secondary">Loading dashboard…</p>;
  if (isError || !d)
    return (
      <div className="p-6">
        <p className="text-text-secondary">No hostel data available yet. Create a hostel to see analytics.</p>
        <Link href="/partner/hostels" className="mt-3 inline-block link-accent">
          ← My hostels
        </Link>
      </div>
    );

  return (
    <div className="mx-auto max-w-6xl pb-12">
      <Link href="/partner/hostels" className="flex items-center gap-1 text-sm link-accent">
        <ArrowLeft className="h-4 w-4" /> My hostels
      </Link>
      <h1 className="mt-3 font-display text-2xl font-semibold text-primary">Hostel performance</h1>
      <p className="text-text-secondary">Live metrics across all your hostels.</p>

      <div className="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Kpi label="Revenue" value={formatInr(Number(d.revenue))} icon={TrendingUp} hint={`${d.totalBookings} bookings`} />
        <Kpi label="Bed occupancy" value={`${d.occupancyPercent.toFixed(1)}%`} icon={Percent} hint={`${d.occupiedBeds}/${d.totalBeds} beds`} />
        <Kpi label="Beds available" value={String(d.availableBeds)} icon={BedDouble} hint={`${d.totalBeds} total beds`} />
        <Kpi label="Private rooms" value={String(d.totalPrivateRooms)} icon={BedDouble} />
        <Kpi label="Cancellation rate" value={`${d.cancellationRate.toFixed(1)}%`} icon={Percent} />
        <Kpi label="Today check-ins" value={String(d.todayCheckIns)} icon={LogIn} />
        <Kpi label="Today check-outs" value={String(d.todayCheckOuts)} icon={LogOut} />
        <Kpi label="Upcoming" value={String(d.upcomingBookingsCount)} icon={CalendarCheck} />
      </div>

      <div className="mt-8 grid gap-6 lg:grid-cols-3">
        <div className="rounded-2xl border border-white/10 bg-white/5 p-5 lg:col-span-2">
          <h2 className="font-semibold text-text-primary">Revenue &amp; booking trend</h2>
          <div className="mt-4">
            <TrendChart series={d.revenueSeries} />
          </div>
        </div>

        <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
          <h2 className="font-semibold text-text-primary">Bed utilization</h2>
          <div className="mt-4 space-y-3 text-sm">
            <UtilBar label="Occupied" value={d.occupiedBeds} total={d.totalBeds} tone="bg-orange-400" />
            <UtilBar label="Available" value={d.availableBeds} total={d.totalBeds} tone="bg-emerald-400" />
            <p className="pt-2 text-xs text-text-muted">{d.totalBeds} total bed(s) across all hostels.</p>
          </div>
        </div>
      </div>

      <div className="mt-8 grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
          <div className="flex items-center gap-2">
            <CalendarCheck className="h-4 w-4 text-text-secondary" />
            <h2 className="font-semibold text-text-primary">Upcoming arrivals</h2>
          </div>
          {d.upcomingBookings.length === 0 ? (
            <p className="mt-3 text-sm text-text-secondary">No upcoming bookings.</p>
          ) : (
            <div className="mt-3 space-y-2">
              {d.upcomingBookings.slice(0, 6).map((b) => (
                <div key={b.id} className="flex items-center justify-between rounded-lg bg-white/5 px-3 py-2 text-sm">
                  <div>
                    <p className="text-text-primary">
                      {b.guestName ?? "Guest"} ·{" "}
                      {b.bookingType === "PRIVATE_ROOM" ? b.privateRoomName ?? "Room" : `${b.dormName ?? "Dorm"} (${b.bedsCount} bed)`}
                    </p>
                    <p className="text-xs text-text-muted">
                      {b.checkIn} → {b.checkOut}
                    </p>
                  </div>
                  <span className="text-xs text-text-secondary">{formatInr(Number(b.pricing?.total))}</span>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-white/10 bg-white/5 p-5">
          <div className="flex items-center gap-2">
            <Star className="h-4 w-4 text-amber-300" />
            <h2 className="font-semibold text-text-primary">Recent reviews</h2>
          </div>
          {d.recentReviews.length === 0 ? (
            <p className="mt-3 text-sm text-text-secondary">No reviews yet.</p>
          ) : (
            <div className="mt-3 space-y-2">
              {d.recentReviews.slice(0, 6).map((rev) => (
                <div key={rev.id} className="rounded-lg bg-white/5 px-3 py-2 text-sm">
                  <div className="flex items-center gap-1 text-text-primary">
                    <Star className="h-3.5 w-3.5 text-amber-300" /> {rev.rating}
                    {rev.guestName && <span className="ml-1 text-xs text-text-muted">· {rev.guestName}</span>}
                  </div>
                  {rev.comment && <p className="mt-1 text-xs text-text-secondary">{rev.comment}</p>}
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
