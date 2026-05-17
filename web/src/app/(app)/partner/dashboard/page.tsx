"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { KpiCard } from "@/components/partner/kpi-card";
import { RevenueChart } from "@/components/partner/revenue-chart";
import { PartnerBookingCard } from "@/components/partner/partner-booking-card";
import { Button } from "@/components/ui/button";
import {
  getPartnerProfile,
  getAnalytics,
  listPartnerInventories,
  listPartnerBookings,
} from "@/lib/api/bookings";
import { partnerTypeLabel } from "@/lib/constants/partner";
import { formatInr } from "@/lib/trips/format";
import { useAuthStore } from "@/store/auth-store";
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
} from "lucide-react";
import { cn } from "@/lib/utils";
import { motion } from "framer-motion";

const PERIODS = [
  { value: "7_DAYS", label: "7D" },
  { value: "30_DAYS", label: "30D" },
  { value: "90_DAYS", label: "90D" },
];

export default function PartnerDashboardPage() {
  const { isAuthenticated } = useAuthStore();
  const [period, setPeriod] = useState("30_DAYS");

  const { data: profile, isError: profileError, error: profileErr } = useQuery({
    queryKey: ["partner-profile"],
    queryFn: () => getPartnerProfile(),
    enabled: isAuthenticated,
    retry: false,
  });

  const { data: analytics } = useQuery({
    queryKey: ["partner-analytics", period],
    queryFn: () => getAnalytics(period),
    enabled: isAuthenticated && !!profile?.data,
    retry: false,
  });

  const { data: inventories } = useQuery({
    queryKey: ["partner-inventories"],
    queryFn: () => listPartnerInventories(),
    enabled: isAuthenticated,
  });

  const { data: bookings } = useQuery({
    queryKey: ["partner-bookings"],
    queryFn: () => listPartnerBookings(),
    enabled: isAuthenticated,
  });

  const partner = profile?.data;
  const stats = analytics?.data;
  const recent = bookings?.data?.slice(0, 5) ?? [];
  const spark = stats?.trends?.map((t) => Number(t.revenue)) ?? [4, 8, 6, 12, 9, 14, 11];

  const statusConfig: Record<string, { cls: string; icon: typeof CheckCircle2; label: string }> = {
    APPROVED: { cls: "bg-emerald-500/15 text-emerald-400 border-emerald-500/20", icon: CheckCircle2, label: "Active" },
    PENDING: { cls: "bg-amber-500/15 text-amber-400 border-amber-500/20", icon: Clock, label: "Under Review" },
    REJECTED: { cls: "bg-red-500/15 text-red-400 border-red-500/20", icon: AlertCircle, label: "Rejected" },
  };

  const statusInfo = partner?.status ? statusConfig[partner.status] : null;

  return (
    <div className="max-w-6xl space-y-8 pb-8">
      {/* ── Header ──────────────────────────────────────── */}
      <motion.header
        initial={{ opacity: 0, y: 16 }}
        animate={{ opacity: 1, y: 0 }}
        className="flex flex-wrap items-start justify-between gap-4"
      >
        <div>
          <p className="font-mono-data text-xs font-semibold uppercase tracking-[0.2em] text-[#D4A853]">
            Partner Hub
          </p>
          <h1 className="mt-1 font-display text-3xl font-bold text-white">
            {partner?.businessName ?? "Your Hosting Hub"}
          </h1>
          <div className="mt-2 flex flex-wrap items-center gap-2">
            {partner?.partnerType && (
              <span className="rounded-full border border-[#D4A853]/20 bg-[#D4A853]/10 px-3 py-1 text-xs font-semibold text-[#D4A853]">
                {partnerTypeLabel(partner.partnerType)}
              </span>
            )}
            {statusInfo && (
              <span className={cn("inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-semibold", statusInfo.cls)}>
                <statusInfo.icon className="h-3.5 w-3.5" />
                {statusInfo.label}
              </span>
            )}
          </div>
        </div>

        <div className="flex gap-2">
          <Link href="/partner/inventory">
            <Button className="bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold hover:from-[#e0b85e] hover:to-[#D4A853]">
              <Plus className="h-4 w-4" />
              Add Listing
            </Button>
          </Link>
        </div>
      </motion.header>

      {/* ── Error state ─────────────────────────────────── */}
      {profileError && (
        <div className="flex items-start gap-3 rounded-2xl border border-red-500/20 bg-red-500/8 p-4">
          <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-red-400" />
          <div>
            <p className="text-sm font-semibold text-red-300">Could not load partner profile</p>
            <p className="mt-1 text-sm text-white/50">
              {(profileErr as Error)?.message}{" "}
              <Link href="/partner/onboard" className="text-[#D4A853] hover:underline">
                Complete onboarding
              </Link>
            </p>
          </div>
        </div>
      )}

      {/* ── Pending review notice ────────────────────────── */}
      {partner?.status === "PENDING" && (
        <div className="flex items-center gap-3 rounded-2xl border border-amber-500/20 bg-amber-500/8 px-5 py-4">
          <Clock className="h-5 w-5 shrink-0 text-amber-400" />
          <p className="text-sm text-amber-200">
            <span className="font-semibold">Application under review</span> — Our team will
            get back to you within 2–3 business days.
          </p>
        </div>
      )}

      {/* ── Period selector ──────────────────────────────── */}
      <div className="flex items-center gap-2">
        <span className="text-xs font-medium text-white/30">Period:</span>
        {PERIODS.map((p) => (
          <button
            key={p.value}
            type="button"
            onClick={() => setPeriod(p.value)}
            className={cn(
              "rounded-lg px-3 py-1.5 text-xs font-semibold transition-all",
              period === p.value
                ? "bg-[#D4A853] text-[#0A0E1A]"
                : "bg-white/5 text-white/40 hover:bg-white/10 hover:text-white"
            )}
          >
            {p.label}
          </button>
        ))}
      </div>

      {/* ── KPI cards ────────────────────────────────────── */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <motion.div
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.05 }}
        >
          <KpiCard
            label="Revenue this period"
            value={formatInr(stats?.totalRevenue ?? 0)}
            trend="+12% vs last period"
            trendUp
            spark={spark}
          />
        </motion.div>
        <motion.div
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
        >
          <KpiCard
            label="Confirmed bookings"
            value={String(stats?.confirmedBookings ?? 0)}
            trend="+3 this week"
            trendUp
            spark={[2, 4, 3, 6, 5, 7, 6]}
          />
        </motion.div>
        <motion.div
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.15 }}
        >
          <KpiCard
            label="Active listings"
            value={String(inventories?.data?.content?.length ?? 0)}
            trend="Manage inventory"
            trendUp
          />
        </motion.div>
        <motion.div
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
        >
          <KpiCard
            label="Avg. rating"
            value="4.7 ★"
            trend="↑ 0.2 this month"
            trendUp
            spark={[4.2, 4.4, 4.5, 4.6, 4.7, 4.7, 4.7]}
          />
        </motion.div>
      </div>

      {/* ── Quick actions ────────────────────────────────── */}
      <div className="grid gap-3 sm:grid-cols-3">
        {[
          { href: "/partner/inventory", icon: Package, label: "Manage Listings", desc: "Edit, pause, or add new listings" },
          { href: "/partner/bookings", icon: Calendar, label: "View All Bookings", desc: "Upcoming, past, and pending" },
          { href: "/partner/messages", icon: MessageSquare, label: "Contact Support", desc: "Get help from the ExploreNEXT team" },
        ].map((action) => (
          <Link
            key={action.href}
            href={action.href}
            className="group flex items-center gap-3 rounded-2xl border border-white/6 bg-white/4 p-4 transition hover:border-[#D4A853]/20 hover:bg-[#D4A853]/5"
          >
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[#D4A853]/10">
              <action.icon className="h-5 w-5 text-[#D4A853]" strokeWidth={1.75} />
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-semibold text-white">{action.label}</p>
              <p className="text-xs text-white/35">{action.desc}</p>
            </div>
            <ArrowRight className="h-4 w-4 shrink-0 text-white/15 transition group-hover:translate-x-0.5 group-hover:text-[#D4A853]" />
          </Link>
        ))}
      </div>

      {/* ── Revenue chart + Recent bookings ─────────────── */}
      <div className="grid gap-6 lg:grid-cols-5">
        <div className="lg:col-span-3">
          <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-5">
            <div className="mb-4 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <BarChart3 className="h-5 w-5 text-[#D4A853]" />
                <h2 className="font-display text-lg font-bold text-white">Revenue Trend</h2>
              </div>
            </div>
            <RevenueChart
              trends={stats?.trends ?? []}
              period={period}
              onPeriodChange={setPeriod}
            />
          </div>
        </div>

        <div className="lg:col-span-2">
          <div className="rounded-2xl border border-white/6 bg-[#111827]/60 p-5">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="font-display text-lg font-bold text-white">Recent Bookings</h2>
              <Link
                href="/partner/bookings"
                className="text-xs font-semibold text-[#D4A853] hover:underline"
              >
                View all →
              </Link>
            </div>

            {recent.length > 0 ? (
              <ul className="space-y-3">
                {recent.map((b) => (
                  <li key={b.id}>
                    <PartnerBookingCard booking={b} />
                  </li>
                ))}
              </ul>
            ) : (
              <div className="flex flex-col items-center justify-center py-10 text-center">
                <Calendar className="h-10 w-10 text-white/15" />
                <p className="mt-3 text-sm font-semibold text-white/40">No bookings yet</p>
                <p className="mt-1 text-xs text-white/25">
                  Bookings will appear here once guests start reserving.
                </p>
              </div>
            )}
          </div>
        </div>
      </div>

      {/* ── Listing performance (empty-state friendly) ───── */}
      {!inventories?.data?.content?.length && (
        <div className="rounded-2xl border border-dashed border-[#D4A853]/20 bg-[#D4A853]/4 p-8 text-center">
          <Package className="mx-auto h-12 w-12 text-[#D4A853]/30" />
          <h3 className="mt-4 font-display text-lg font-bold text-white">No listings yet</h3>
          <p className="mt-2 text-sm text-white/40">
            Add your first listing to start receiving bookings from 2.4M+ travelers.
          </p>
          <Link href="/partner/inventory" className="mt-5 inline-block">
            <Button className="bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] font-bold">
              <Plus className="h-4 w-4" />
              Add Your First Listing
            </Button>
          </Link>
        </div>
      )}
    </div>
  );
}
