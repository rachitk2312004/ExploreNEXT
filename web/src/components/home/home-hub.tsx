"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { getCurrentUser } from "@/lib/api/users";
import { useAuthStore } from "@/store/auth-store";
import { useTravelStats } from "@/hooks/use-travel-stats";
import { JourneyKickoffCard } from "@/components/home/travel-stats-grid";
import { INTEREST_META } from "@/lib/constants/interests";
import { PREMIUM_PRICE } from "@/lib/constants/subscription";
import type { TravelInterest } from "@/lib/types";
import {
  MapPin,
  Rss,
  Plane,
  Map,
  Bookmark,
  Star,
  Settings,
  Calendar,
  Globe,
  ChevronRight,
  ChevronDown,
  MapPinned,
  Zap,
  Crown,
} from "lucide-react";
import { useState } from "react";
import { getPlanTripHref } from "@/lib/plan-trip";
import { isPremiumUser } from "@/lib/premium";
import { motion } from "framer-motion";

const exploreLinks = [
  {
    href: "/explore",
    label: "Discover",
    description: "Trending destinations & hidden gems",
    icon: MapPin,
    color: "from-[#D4A853]/15 to-[#D4A853]/5",
    iconColor: "text-[#D4A853]",
  },
  {
    href: "/feed",
    label: "Community",
    description: "Stories and tips from real explorers",
    icon: Rss,
    color: "from-[#E8614D]/15 to-[#E8614D]/5",
    iconColor: "text-[#E8614D]",
  },
];

const libraryLinks = [
  { href: "/profile/trips", label: "My Trips", description: "Itineraries & plans", icon: Map },
  { href: "/profile/saved", label: "Saved Places", description: "Your wishlist", icon: Bookmark },
  { href: "/profile/reviews", label: "My Reviews", description: "Places you rated", icon: Star },
  { href: "/profile/settings", label: "Settings", description: "Account & preferences", icon: Settings },
];

function formatDob(iso?: string) {
  if (!iso) return null;
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleDateString("en-IN", { day: "numeric", month: "long", year: "numeric" });
}

export function HomeHub() {
  const [detailsOpen, setDetailsOpen] = useState(false);
  const setUser = useAuthStore((s) => s.setUser);
  const user = useAuthStore((s) => s.user);

  const { data } = useQuery({
    queryKey: ["me"],
    queryFn: async () => {
      const res = await getCurrentUser();
      if (res.data) setUser(res.data);
      return res.data;
    },
  });

  const display = data ?? user;
  const profile = display?.profile;
  const interests = (profile?.interests ?? []) as TravelInterest[];
  const firstName = display?.fullName?.split(" ")[0] ?? "Traveler";
  const { data: stats } = useTravelStats(display?.id);
  const tripCount = stats?.trips ?? 0;
  const planTripHref = getPlanTripHref(display?.subscriptionType);
  const showKickoff = !stats?.hasActiveJourney;
  const premium = isPremiumUser(display);

  return (
    <div className="space-y-6">
      {/* ── Greeting header ────────────────────────────── */}
      <motion.div
        initial={{ opacity: 0, y: 16 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5 }}
        className="flex items-start justify-between gap-4"
      >
        <div>
          <p className="font-mono-data text-xs font-semibold uppercase tracking-[0.2em] text-[#D4A853]">
            Welcome back
          </p>
          <h1 className="mt-1 font-display text-3xl font-bold text-white">
            {firstName}
            {premium && (
              <span className="ml-2 inline-flex items-center gap-1 rounded-full bg-gradient-to-r from-[#D4A853] to-[#c19635] px-2.5 py-0.5 text-xs font-bold text-[#0A0E1A]">
                <Crown className="h-3 w-3" />
                Pro
              </span>
            )}
          </h1>
          <p className="mt-1 text-sm text-white/45">
            Ready for your next adventure?
          </p>
        </div>

        {/* Quick actions */}
        <div className="hidden shrink-0 flex-col gap-2 sm:flex">
          <Link
            href={planTripHref}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#D4A853] to-[#c19635] px-4 py-2 text-sm font-bold text-[#0A0E1A] shadow-lg shadow-[#D4A853]/20 transition hover:scale-[1.02]"
          >
            <Plane className="h-4 w-4" />
            Plan a Trip
          </Link>
          {tripCount > 0 && (
            <Link
              href="/profile/trips"
              className="inline-flex items-center gap-2 rounded-xl border border-[#D4A853]/20 bg-[#D4A853]/8 px-4 py-2 text-sm font-semibold text-[#D4A853] transition hover:bg-[#D4A853]/12"
            >
              <Map className="h-4 w-4" />
              {tripCount} {tripCount === 1 ? "Trip" : "Trips"}
            </Link>
          )}
        </div>
      </motion.div>

      {/* ── Journey kickoff or quick actions ───────────── */}
      {showKickoff ? (
        <JourneyKickoffCard firstName={firstName} planTripHref={planTripHref} />
      ) : (
        <section className="flex flex-wrap gap-3 sm:hidden">
          <Link
            href={planTripHref}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#D4A853] to-[#c19635] px-5 py-2.5 text-sm font-bold text-[#0A0E1A] shadow-lg shadow-[#D4A853]/25 transition hover:scale-[1.02]"
          >
            <Plane className="h-4 w-4" />
            Plan a trip
          </Link>
          {tripCount > 0 && (
            <Link
              href="/profile/trips"
              className="inline-flex items-center gap-2 rounded-xl border border-[#D4A853]/20 bg-[#D4A853]/8 px-5 py-2.5 text-sm font-semibold text-[#D4A853] transition hover:bg-[#D4A853]/12"
            >
              <Map className="h-4 w-4" />
              {tripCount} {tripCount === 1 ? "trip" : "trips"}
            </Link>
          )}
        </section>
      )}

      {/* ── Pro upgrade banner (free users only) ────────── */}
      {!premium && (
        <motion.div
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
          className="flex items-center justify-between gap-4 rounded-2xl border border-[#D4A853]/15 bg-gradient-to-r from-[#D4A853]/8 via-[#1C2340]/80 to-[#D4A853]/5 px-5 py-4"
        >
          <div className="flex items-center gap-3">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#D4A853]/15">
              <Zap className="h-4 w-4 text-[#D4A853]" />
            </div>
            <div>
              <p className="text-sm font-semibold text-white">
                Unlock ExploreNEXT Pro
              </p>
              <p className="text-xs text-white/45">
                Early access to deals, priority support, and exclusive destinations. From ₹{PREMIUM_PRICE}/mo
              </p>
            </div>
          </div>
          <Link
            href="/subscription"
            className="shrink-0 rounded-xl bg-gradient-to-r from-[#D4A853] to-[#c19635] px-4 py-2 text-xs font-bold text-[#0A0E1A] transition hover:scale-[1.02]"
          >
            Upgrade ✦
          </Link>
        </motion.div>
      )}

      {/* ── Pro perks card (pro users) ───────────────────── */}
      {premium && (
        <motion.div
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
          className="flex items-center gap-4 rounded-2xl border border-[#D4A853]/25 bg-gradient-to-r from-[#D4A853]/10 via-[#1C2340]/80 to-[#D4A853]/5 px-5 py-4"
        >
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-[#D4A853]/30 to-[#D4A853]/10">
            <Crown className="h-4 w-4 text-[#D4A853]" />
          </div>
          <div className="flex-1">
            <p className="text-sm font-bold text-[#D4A853]">Pro Perks Active ✓</p>
            <p className="text-xs text-white/45">
              Exclusive deals, priority support, and premium destinations are unlocked.
            </p>
          </div>
        </motion.div>
      )}

      {/* ── Explore section ──────────────────────────────── */}
      <section>
        <p className="font-mono-data text-[10px] font-bold uppercase tracking-[0.18em] text-white/25">
          Explore
        </p>
        <div className="mt-3 grid gap-3 sm:grid-cols-2">
          {exploreLinks.map((item, i) => (
            <motion.div
              key={item.href}
              initial={{ opacity: 0, y: 12 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: i * 0.08 + 0.1 }}
            >
              <Link
                href={item.href}
                className={`group flex items-center gap-4 rounded-2xl border border-white/8 bg-gradient-to-r ${item.color} p-4 backdrop-blur-sm transition hover:border-[#D4A853]/20`}
              >
                <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-white/8">
                  <item.icon className={`h-5 w-5 ${item.iconColor}`} strokeWidth={1.75} />
                </div>
                <div className="min-w-0 flex-1">
                  <p className="font-semibold text-white">{item.label}</p>
                  <p className="text-sm text-white/45">{item.description}</p>
                </div>
                <ChevronRight className="h-5 w-5 text-white/20 transition-transform group-hover:translate-x-0.5 group-hover:text-[#D4A853]" />
              </Link>
            </motion.div>
          ))}

          {premium && (
            <Link
              href="/places/submit"
              className="group flex items-center gap-4 rounded-2xl border border-[#D4A853]/15 bg-gradient-to-r from-[#D4A853]/10 to-[#D4A853]/5 p-4 backdrop-blur-sm transition hover:border-[#D4A853]/30"
            >
              <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#D4A853]/12">
                <MapPinned className="h-5 w-5 text-[#D4A853]" strokeWidth={1.75} />
              </div>
              <div className="min-w-0 flex-1">
                <p className="font-semibold text-white">
                  Suggest a Place{" "}
                  <span className="gold-badge ml-1">Pro</span>
                </p>
                <p className="text-sm text-white/45">Share a hidden gem with the community</p>
              </div>
              <ChevronRight className="h-5 w-5 text-white/20 transition-transform group-hover:translate-x-0.5 group-hover:text-[#D4A853]" />
            </Link>
          )}
        </div>
      </section>

      {/* ── Library section ──────────────────────────────── */}
      <section>
        <p className="font-mono-data text-[10px] font-bold uppercase tracking-[0.18em] text-white/25">
          Your Library
        </p>
        <div className="mt-3 grid gap-3 sm:grid-cols-2">
          {libraryLinks.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className="group flex items-center gap-3 rounded-xl border border-white/6 bg-white/4 p-4 transition hover:border-[#D4A853]/20 hover:bg-[#D4A853]/5"
            >
              <item.icon className="h-5 w-5 shrink-0 text-[#D4A853]/70" strokeWidth={1.75} />
              <div className="min-w-0 flex-1">
                <p className="font-medium text-white">{item.label}</p>
                <p className="text-xs text-white/35">{item.description}</p>
              </div>
              <ChevronRight className="h-4 w-4 shrink-0 text-white/15 group-hover:text-[#D4A853]" />
            </Link>
          ))}
        </div>
      </section>

      {/* ── Traveler profile details ─────────────────────── */}
      <section className="overflow-hidden rounded-2xl border border-white/6 bg-white/4">
        <button
          type="button"
          onClick={() => setDetailsOpen((o) => !o)}
          className="flex w-full items-center justify-between p-5 text-left"
        >
          <div>
            <h2 className="font-display text-lg font-bold text-white">
              About {firstName}
            </h2>
            <p className="mt-0.5 text-sm text-white/40">Travel interests & identity</p>
          </div>
          <ChevronDown
            className={`h-5 w-5 text-white/30 transition-transform ${detailsOpen ? "rotate-180" : ""}`}
          />
        </button>

        {detailsOpen && (
          <div className="space-y-5 border-t border-white/6 px-5 pb-5 pt-4">
            <dl className="grid gap-3 sm:grid-cols-2">
              <div className="flex gap-3 rounded-xl border border-white/6 bg-white/3 p-4">
                <Calendar className="mt-0.5 h-5 w-5 shrink-0 text-[#D4A853]" />
                <div>
                  <dt className="text-xs font-semibold uppercase tracking-wide text-white/30">
                    Date of birth
                  </dt>
                  <dd className="mt-1 text-sm text-white">
                    {formatDob(profile?.dateOfBirth) ?? "Not provided"}
                  </dd>
                </div>
              </div>
              <div className="flex gap-3 rounded-xl border border-white/6 bg-white/3 p-4">
                <Globe className="mt-0.5 h-5 w-5 shrink-0 text-[#E8614D]" />
                <div>
                  <dt className="text-xs font-semibold uppercase tracking-wide text-white/30">
                    Nationality
                  </dt>
                  <dd className="mt-1 text-sm text-white">
                    {profile?.nationality ?? "Not provided"}
                  </dd>
                </div>
              </div>
            </dl>

            <div>
              <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-white/30">
                Travel interests
              </p>
              {interests.length > 0 ? (
                <ul className="flex flex-wrap gap-2">
                  {interests.map((key) => {
                    const meta = INTEREST_META[key];
                    if (!meta) return null;
                    const Icon = meta.icon;
                    return (
                      <li
                        key={key}
                        className="inline-flex items-center gap-2 rounded-full border border-[#D4A853]/20 bg-[#D4A853]/10 px-3 py-1 text-sm text-[#D4A853]"
                      >
                        <Icon className="h-3.5 w-3.5" />
                        {meta.label}
                      </li>
                    );
                  })}
                </ul>
              ) : (
                <p className="text-sm text-white/40">
                  <Link href="/profile/complete" className="font-medium text-[#D4A853] hover:underline">
                    Complete your profile
                  </Link>{" "}
                  to get 3× better recommendations.
                </p>
              )}
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
