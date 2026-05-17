"use client";

import Link from "next/link";
import { motion } from "framer-motion";
import {
  Map,
  MapPin,
  Camera,
  Footprints,
  Star,
  Bookmark,
  Plane,
  Sparkles,
} from "lucide-react";
import type { TravelStats } from "@/hooks/use-travel-stats";
import { PLAN_TRIP_PATH } from "@/lib/plan-trip";
import { cn } from "@/lib/utils";

const STAT_CONFIG = [
  {
    key: "trips" as const,
    label: "Trips",
    sub: "planned",
    icon: Map,
    href: "/profile/trips",
    color: "text-cyan-400",
  },
  {
    key: "placesToVisit" as const,
    label: "To visit",
    sub: "on your route",
    icon: MapPin,
    href: PLAN_TRIP_PATH,
    color: "text-orange-400",
  },
  {
    key: "placesVisited" as const,
    label: "Visited",
    sub: "memories",
    icon: Footprints,
    href: "/profile/trips",
    color: "text-emerald-400",
  },
  {
    key: "stories" as const,
    label: "Stories",
    sub: "you shared",
    icon: Camera,
    href: "/feed",
    color: "text-violet-400",
  },
  {
    key: "reviews" as const,
    label: "Reviews",
    sub: "written",
    icon: Star,
    href: "/profile/reviews",
    color: "text-amber-400",
  },
  {
    key: "savedPlaces" as const,
    label: "Saved",
    sub: "wishlist",
    icon: Bookmark,
    href: "/profile/saved",
    color: "text-pink-400",
  },
];

function StatValue({ value }: { value: number }) {
  if (value > 0) {
    return (
      <span className="font-mono-data text-2xl font-bold text-[#D4A853]">
        {value}
      </span>
    );
  }
  return <span className="font-mono-data text-2xl font-bold text-white/20">0</span>;
}

export function TravelStatsGrid({
  stats,
  className,
}: {
  stats: TravelStats;
  className?: string;
}) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      className={cn("grid grid-cols-3 gap-2 sm:grid-cols-6 sm:gap-3", className)}
    >
      {STAT_CONFIG.map((item, i) => {
        const value = stats[item.key];
        const Icon = item.icon;
        return (
          <Link
            key={item.key}
            href={item.href}
            className="group stat-card rounded-2xl px-2 py-3 text-center sm:px-3 sm:py-4"
          >
            <motion.div
              initial={{ opacity: 0, scale: 0.95 }}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ delay: i * 0.05 }}
            >
              <Icon
                className={cn("mx-auto h-4 w-4 opacity-80", item.color)}
                strokeWidth={1.75}
              />
              <div className="mt-2">
                <StatValue value={value} />
              </div>
              <p className="mt-1 text-[10px] font-semibold uppercase tracking-wide text-white/40 group-hover:text-white/65 sm:text-xs">
                {item.label}
              </p>
              <p className="hidden text-[10px] text-white/25 sm:block">{item.sub}</p>
            </motion.div>
          </Link>
        );
      })}
    </motion.div>
  );
}

export function JourneyKickoffCard({
  firstName,
  planTripHref,
}: {
  firstName: string;
  planTripHref: string;
}) {
  return (
    <motion.section
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      className="relative overflow-hidden rounded-2xl border border-[#D4A853]/20 bg-gradient-to-br from-[#1C2340] via-[#111827] to-[#0A0E1A] p-7"
    >
      <div
        aria-hidden
        className="pointer-events-none absolute -right-12 -top-12 h-48 w-48 rounded-full bg-[#D4A853]/10 blur-3xl"
      />
      <div className="relative">
        <p className="font-mono-data text-xs font-semibold uppercase tracking-[0.22em] text-[#D4A853]">
          Your next adventure awaits
        </p>
        <h2 className="mt-2 font-display text-2xl font-bold text-white">
          {firstName}, the world is waiting for you.
        </h2>
        <p className="mt-2 max-w-lg text-sm leading-relaxed text-white/50">
          No trips yet — let&apos;s change that. Plan your first journey and start collecting
          memories that last a lifetime.
        </p>
        <div className="mt-6 flex flex-wrap gap-3">
          <Link
            href={planTripHref}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#D4A853] to-[#c19635] px-5 py-2.5 text-sm font-bold text-[#0A0E1A] shadow-lg shadow-[#D4A853]/25 transition hover:scale-[1.02]"
          >
            <Plane className="h-4 w-4" />
            Plan your first trip →
          </Link>
          <Link
            href="/explore"
            className="inline-flex items-center gap-2 rounded-xl border border-white/12 bg-white/5 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-white/10"
          >
            <Sparkles className="h-4 w-4" />
            Discover destinations
          </Link>
        </div>
      </div>
    </motion.section>
  );
}
