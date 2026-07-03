"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { KpiCard } from "@/components/partner/kpi-card";
import { RevenueChart } from "@/components/partner/revenue-chart";
import { PartnerBookingCard } from "@/components/partner/partner-booking-card";
import { Button } from "@/components/ui/button";
import { getPartnerProfile } from "@/lib/api/bookings";
import { getPartnerDashboard } from "@/lib/api/partner";
import { partnerTypeLabel } from "@/lib/constants/partner";
import { formatInr } from "@/lib/trips/format";
import { useAuthStore } from "@/store/auth-store";
import { listPartnerBookings } from "@/lib/api/bookings";
import {
  Package,
  MessageSquare,
  Plus,
  Calendar,
  AlertCircle,
  CheckCircle2,
  Clock,
  ArrowRight,
  BarChart3,
  Star,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { motion } from "framer-motion";

export default function PartnerDashboardPage() {
  const { isAuthenticated } = useAuthStore();

  const { data: profile, isError: profileError } = useQuery({
    queryKey: ["partner-profile"],
    queryFn: () => getPartnerProfile(),
    enabled: isAuthenticated,
    retry: false,
  });

  const { data: dashboard, isLoading: dashLoading } = useQuery({
    queryKey: ["partner-dashboard"],
    queryFn: () => getPartnerDashboard(),
    enabled: isAuthenticated && !!profile?.data,
    retry: false,
  });

  const { data: bookings } = useQuery({
    queryKey: ["partner-bookings", "dashboard"],
    queryFn: () => listPartnerBookings(),
    enabled: isAuthenticated,
  });

  const partner = profile?.data;
  const stats = dashboard?.data;
  const recent = bookings?.data?.slice(0, 5) ?? [];

  const statusConfig: Record<string, { cls: string; icon: typeof CheckCircle2; label: string }> = {
    APPROVED: { cls: "bg-emerald-500/15 text-emerald-400 border-emerald-500/20", icon: CheckCircle2, label: "Active" },
    PENDING: { cls: "bg-amber-500/15 text-amber-400 border-amber-500/20", icon: Clock, label: "Under Review" },
    REJECTED: { cls: "bg-red-500/15 text-red-400 border-red-500/20", icon: AlertCircle, label: "Rejected" },
  };

  const statusInfo = partner?.status ? statusConfig[partner.status] : null;
  const StatusIcon = statusInfo?.icon ?? Clock;

  if (profileError) {
    return (
      <div className="mx-auto max-w-lg text-center">
        <AlertCircle className="mx-auto h-10 w-10 text-danger" />
        <h1 className="mt-4 font-display text-xl font-semibold text-primary">Partner profile unavailable</h1>
        <p className="mt-2 text-sm text-text-secondary">Complete onboarding or ensure booking-service is running.</p>
        <Button asChild className="mt-6">
          <Link href="/partner/onboard">Complete onboarding</Link>
        </Button>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-5xl pb-10">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <p className="font-mono-data text-xs uppercase tracking-widest text-orange-400">Partner Hub</p>
          <h1 className="mt-1 font-display text-3xl font-semibold text-primary">
            {partner?.businessName ?? "Your business"}
          </h1>
          <p className="mt-1 text-sm text-text-secondary">
            {partner ? partnerTypeLabel(partner.partnerType as never) : "—"}
            {statusInfo && (
              <span className={cn("ml-3 inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-xs", statusInfo.cls)}>
                <StatusIcon className="h-3 w-3" />
                {statusInfo.label}
              </span>
            )}
          </p>
        </div>
        <div className="flex gap-2">
          <Button asChild variant="outline" size="sm">
            <Link href="/partner/messages">
              <MessageSquare className="mr-2 h-4 w-4" />
              Messages
            </Link>
          </Button>
          <Button asChild size="sm">
            <Link href="/partner/inventory">
              <Plus className="mr-2 h-4 w-4" />
              Add listing
            </Link>
          </Button>
        </div>
      </div>

      {dashLoading ? (
        <p className="mt-12 text-center text-text-secondary">Loading dashboard…</p>
      ) : (
        <motion.div initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <KpiCard label="Total listings" value={String(stats?.totalListings ?? 0)} icon={Package} />
          <KpiCard label="Active listings" value={String(stats?.activeListings ?? 0)} icon={CheckCircle2} />
          <KpiCard label="Total bookings" value={String(stats?.totalBookings ?? 0)} icon={Calendar} />
          <KpiCard
            label="Monthly earnings"
            value={formatInr(Number(stats?.monthlyEarnings ?? 0))}
            icon={BarChart3}
          />
          <KpiCard label="Occupancy" value={`${Math.round((stats?.occupancyRate ?? 0) * 100)}%`} icon={BarChart3} />
          <KpiCard
            label="Avg rating"
            value={stats?.averageRating != null ? `${stats.averageRating} ★` : "—"}
            icon={Star}
          />
          <KpiCard label="Pending listings" value={String(stats?.pendingApprovalListings ?? 0)} icon={Clock} />
        </motion.div>
      )}

      <div className="mt-10 grid gap-8 lg:grid-cols-2">
        <div>
          <div className="mb-4 flex items-center justify-between">
            <h2 className="font-display text-lg font-semibold text-primary">Revenue trend</h2>
            <Link href="/partner/analytics" className="text-sm link-accent flex items-center gap-1">
              Analytics <ArrowRight className="h-3 w-3" />
            </Link>
          </div>
          <RevenueChart trends={[]} />
        </div>
        <div>
          <div className="mb-4 flex items-center justify-between">
            <h2 className="font-display text-lg font-semibold text-primary">Recent bookings</h2>
            <Link href="/partner/bookings" className="text-sm link-accent flex items-center gap-1">
              View all <ArrowRight className="h-3 w-3" />
            </Link>
          </div>
          {recent.length === 0 ? (
            <p className="rounded-xl border border-border bg-surface/50 p-6 text-center text-sm text-text-secondary">
              No bookings yet. Listings appear in search once approved.
            </p>
          ) : (
            <ul className="space-y-3">
              {recent.map((b) => (
                <li key={b.id}>
                  <PartnerBookingCard booking={b} />
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </div>
  );
}
