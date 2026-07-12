"use client";

import { motion } from "framer-motion";
import Link from "next/link";
import { Crown, MapPin, Award, Sparkles, Settings } from "lucide-react";
import { CINEMATIC_DESTINATIONS } from "@/lib/design/destinations";
import { TravelStatsGrid } from "@/components/home/travel-stats-grid";
import type { TravelStats } from "@/hooks/use-travel-stats";

interface ProfileHeaderProps {
  name: string;
  email?: string;
  subscriptionType: string;
  subscriptionActive?: boolean;
  imageUrl?: string;
  stats: TravelStats;
}

export function ProfileHeader({
  name,
  email,
  subscriptionType: _subscriptionType,
  subscriptionActive,
  imageUrl,
  stats,
}: ProfileHeaderProps) {
  const isPremium = subscriptionActive === true;
  const initial = name.charAt(0).toUpperCase();
  const cover = CINEMATIC_DESTINATIONS[2].image;
  const level =
    stats.placesVisited >= 10
      ? "Explorer"
      : stats.placesVisited >= 3 || stats.trips >= 2
        ? "Wanderer"
        : stats.trips >= 1
          ? "Adventurer"
          : "Newcomer";

  return (
    <motion.div
      initial={{ opacity: 0, y: 20 }}
      animate={{ opacity: 1, y: 0 }}
      className="mb-8 overflow-hidden rounded-[var(--radius-card)] border border-white/8 shadow-[var(--shadow-elevated)]"
    >
      <div className="relative h-[200px] overflow-hidden sm:h-[220px]">
        <motion.div
          className="absolute inset-0 bg-cover bg-center"
          style={{ backgroundImage: `url(${cover})` }}
          whileHover={{ scale: 1.05 }}
          transition={{ duration: 8 }}
        />
        <div className="absolute inset-0 bg-gradient-to-t from-[#070b14] via-[#070b14]/60 to-transparent" />
        <div
          className="absolute inset-0 opacity-50"
          style={{
            background:
              "radial-gradient(ellipse at 80% 20%, rgba(249,115,22,0.35), transparent 50%)",
          }}
        />

        <div className="absolute left-6 top-6 flex items-center gap-2 rounded-full border border-white/15 bg-black/30 px-3 py-1.5 text-xs font-medium text-white backdrop-blur-md">
          <Award className="h-3.5 w-3.5 text-orange-400" />
          Level: {level}
        </div>

        <div className="absolute right-6 top-6 flex items-center gap-2">
          {isPremium && (
            <span className="inline-flex items-center gap-1.5 rounded-full border border-orange-400/30 bg-orange-500/20 px-3 py-1.5 text-xs font-semibold text-orange-200 backdrop-blur-md">
              <Crown className="h-3.5 w-3.5" />
              Premium
            </span>
          )}
          <Link
            href="/profile/settings"
            className="flex h-9 w-9 items-center justify-center rounded-full border border-white/15 bg-black/30 text-white backdrop-blur-md transition hover:bg-white/10"
            aria-label="Account settings"
          >
            <Settings className="h-4 w-4" />
          </Link>
        </div>

        <div className="absolute -bottom-14 left-8 flex h-28 w-28 items-center justify-center overflow-hidden rounded-full border-4 border-[#0f172a] bg-gradient-to-br from-cyan-600 to-orange-500 p-1 shadow-[0_0_40px_rgba(34,211,238,0.3)]">
          <div className="flex h-full w-full items-center justify-center overflow-hidden rounded-full bg-[#0f172a]">
            {imageUrl ? (
              <img src={imageUrl} alt="" className="h-full w-full object-cover" />
            ) : (
              <span className="font-display text-4xl font-bold text-white">{initial}</span>
            )}
          </div>
        </div>
      </div>

      <div className="bg-[#0f172a]/90 px-6 pb-6 pt-20 backdrop-blur-sm sm:px-8 sm:pb-8">
        <h1 className="font-display text-3xl font-bold tracking-tight text-white">{name}</h1>
        {email ? <p className="mt-1 text-sm text-slate-400">{email}</p> : null}

        <div className="mt-4 flex flex-wrap gap-2">
          <span className="inline-flex items-center gap-1.5 rounded-full border border-cyan-500/20 bg-cyan-500/10 px-3 py-1 text-xs text-cyan-300">
            <MapPin className="h-3 w-3" />
            Traveler
          </span>
          <span className="inline-flex items-center gap-1.5 rounded-full border border-white/10 bg-white/5 px-3 py-1 text-xs text-slate-300">
            <Sparkles className="h-3 w-3 text-orange-400" />
            AI insights enabled
          </span>
        </div>

        <div className="mt-6">
          <p className="mb-3 font-mono-data text-[10px] uppercase tracking-[0.2em] text-slate-500">
            Your travel journey
          </p>
          <TravelStatsGrid stats={stats} />
        </div>
      </div>
    </motion.div>
  );
}
