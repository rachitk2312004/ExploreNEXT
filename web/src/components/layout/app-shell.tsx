"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { motion } from "framer-motion";
import { useState } from "react";
import { useAuthStore } from "@/store/auth-store";
import { isPremiumUser } from "@/lib/premium";
import { PremiumUpgradeModal } from "@/components/subscription/premium-upgrade-modal";
import { logout, logoutAllDevices } from "@/lib/auth-logout";
import {
  Compass,
  LayoutDashboard,
  Settings,
  Map,
  Bookmark,
  Star,
  Rss,
  CreditCard,
  Shield,
  Sparkles,
  Lock,
  LogOut,
  MapPin,
  MapPinned,
  Flame,
  MessageSquare,
  Package,
  CalendarCheck,
  Calendar,
  BarChart3,
  DollarSign,
  Plus,
  Hotel,
  BedDouble,
  Car,
  Home,
  Bus,
  Bike,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { isPartnerUser } from "@/lib/auth-routing";
import { NotificationsLink } from "@/components/layout/notifications-link";

// ── Traveler nav ────────────────────────────────────────
const primaryNav = [
  {
    href: "/dashboard",
    label: "Overview",
    icon: LayoutDashboard,
    match: (p: string) => p === "/dashboard",
  },
  {
    href: "/planner",
    label: "AI Planner",
    icon: Sparkles,
    match: (p: string) => p.startsWith("/planner"),
  },
  {
    href: "/explore",
    label: "Discover",
    icon: MapPin,
    match: (p: string) => p === "/explore",
  },
  {
    href: "/feed",
    label: "Community",
    icon: Rss,
    match: (p: string) => p.startsWith("/feed"),
  },
];

const libraryNav = [
  {
    href: "/profile/trips",
    label: "My Trips",
    icon: Map,
    match: (p: string) => p.startsWith("/profile/trips"),
  },
  {
    href: "/my-bookings/hotels",
    label: "Hotel Bookings",
    icon: CalendarCheck,
    match: (p: string) => p === "/my-bookings/hotels" || p.startsWith("/my-bookings/hotels"),
  },
  {
    href: "/my-bookings/hostels",
    label: "Hostel Bookings",
    icon: BedDouble,
    match: (p: string) => p.startsWith("/my-bookings/hostels"),
  },
  {
    href: "/my-bookings/houses",
    label: "Homestay Bookings",
    icon: Home,
    match: (p: string) => p.startsWith("/my-bookings/houses"),
  },
  {
    href: "/my-bookings/taxis",
    label: "Taxi Rides",
    icon: Car,
    match: (p: string) => p.startsWith("/my-bookings/taxis"),
  },
  {
    href: "/my-bookings/buses",
    label: "Bus Bookings",
    icon: Bus,
    match: (p: string) => p.startsWith("/my-bookings/buses"),
  },
  {
    href: "/my-bookings/bikes",
    label: "Bike Rentals",
    icon: Bike,
    match: (p: string) => p.startsWith("/my-bookings/bikes"),
  },
  {
    href: "/my-bookings/cars",
    label: "Car Rentals",
    icon: Car,
    match: (p: string) => p.startsWith("/my-bookings/cars"),
  },
  {
    href: "/profile/saved",
    label: "Saved",
    icon: Bookmark,
    match: (p: string) => p.startsWith("/profile/saved"),
  },
  {
    href: "/profile/reviews",
    label: "Reviews",
    icon: Star,
    match: (p: string) => p.startsWith("/profile/reviews"),
  },
];

const accountNav = [
  {
    href: "/subscription",
    label: "Upgrade to Pro",
    icon: CreditCard,
    match: (p: string) => p.startsWith("/subscription"),
  },
  {
    href: "/profile/finance",
    label: "Payments",
    icon: CreditCard,
    match: (p: string) => p.startsWith("/profile/finance"),
  },
  {
    href: "/profile/settings",
    label: "Settings",
    icon: Settings,
    match: (p: string) => p.startsWith("/profile/settings"),
  },
];

const proNav = [
  {
    href: "/subscription",
    label: "Exclusive Deals",
    icon: Flame,
    match: (p: string) => p.startsWith("/subscription"),
  },
  {
    href: "/profile/settings",
    label: "Priority Support",
    icon: MessageSquare,
    match: (p: string) => p.startsWith("/profile/settings"),
  },
];

const premiumLibraryNav = {
  href: "/places/submit",
  label: "Suggest a Place",
  icon: MapPinned,
  match: (p: string) => p.startsWith("/places/submit"),
};

// ── Partner nav ─────────────────────────────────────────
const partnerNav = [
  {
    label: "Hub",
    items: [
      { href: "/partner/dashboard", label: "Dashboard", icon: LayoutDashboard },
      { href: "/partner/hotels", label: "Hotels", icon: Hotel },
      { href: "/partner/hostels", label: "Hostels", icon: BedDouble },
      { href: "/partner/houses", label: "Homestays", icon: Home },
      { href: "/partner/taxis", label: "Taxis", icon: Car },
      { href: "/partner/buses", label: "Buses", icon: Bus },
      { href: "/partner/bikes", label: "Bikes", icon: Bike },
      { href: "/partner/cars", label: "Cars", icon: Car },
      { href: "/partner/inventory", label: "My Listings", icon: Package },
      { href: "/partner/bookings", label: "Bookings", icon: CalendarCheck },
      { href: "/partner/calendar", label: "Calendar", icon: Calendar },
    ],
  },
  {
    label: "Insights",
    items: [
      { href: "/partner/analytics", label: "Analytics", icon: BarChart3 },
      { href: "/partner/finance", label: "Finance", icon: DollarSign },
      { href: "/partner/earnings", label: "Earnings", icon: DollarSign },
      { href: "/partner/reviews", label: "Reviews", icon: Star },
    ],
  },
  {
    label: "Support",
    items: [
      { href: "/partner/messages", label: "Support", icon: MessageSquare },
      { href: "/partner/settings", label: "Settings", icon: Settings },
    ],
  },
];

const partnerMobileNav = [
  { href: "/partner/dashboard", label: "Dashboard", icon: LayoutDashboard },
  { href: "/partner/inventory", label: "Listings", icon: Package },
  { href: "/partner/bookings", label: "Bookings", icon: CalendarCheck },
  { href: "/partner/messages", label: "Support", icon: MessageSquare },
];

// ── Shared components ───────────────────────────────────
function NavSection({ label }: { label: string }) {
  return (
    <p className="mb-1 mt-5 px-3 text-[9px] font-bold uppercase tracking-[0.18em] text-white/25">
      {label}
    </p>
  );
}

function NavLink({
  item,
  pathname,
  pro = false,
  layoutId = "nav-active",
}: {
  item: { href: string; label: string; icon: React.ElementType; match: (p: string) => boolean };
  pathname: string;
  pro?: boolean;
  layoutId?: string;
}) {
  const active = item.match(pathname);
  return (
    <Link href={item.href} className="relative">
      {active && (
        <motion.span
          layoutId={layoutId}
          className="absolute inset-0 rounded-xl bg-gradient-to-r from-[#D4A853]/20 to-[#D4A853]/5 shadow-[0_0_16px_rgba(212,168,83,0.15)]"
          transition={{ type: "spring", stiffness: 380, damping: 30 }}
        />
      )}
      <span
        className={cn(
          "relative flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors duration-200",
          active
            ? "text-[#D4A853]"
            : pro
              ? "text-[#D4A853]/70 hover:text-[#D4A853]"
              : "text-white/45 hover:text-white"
        )}
      >
        <item.icon
          className={cn("h-[17px] w-[17px] shrink-0", active && "text-[#D4A853]")}
          strokeWidth={1.75}
        />
        {item.label}
      </span>
    </Link>
  );
}

// ── Shell ───────────────────────────────────────────────
export function AppShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const { user, clearSession } = useAuthStore();
  const p = pathname ?? "";
  const isPro = isPremiumUser(user);
  const [showPlannerUpgrade, setShowPlannerUpgrade] = useState(false);
  const isAdmin = user?.roles.includes("ADMIN");
  const isPartner = isPartnerUser(user);
  /** Onboarding is complete once the booking-service partner profile exists. */
  const hasOnboarded = Boolean(user?.bookingPartnerId);
  /** Partner who has finished onboarding sees the full Hub nav. */
  const isPartnerMode = isPartner && hasOnboarded;
  /** Partner who still needs to complete onboarding sees only the setup CTA. */
  const isPartnerOnboarding = isPartner && !hasOnboarded;

  const showSuggestPlace = isPro;
  const libraryItems = showSuggestPlace ? [...libraryNav, premiumLibraryNav] : libraryNav;

  const handleLogout = () => {
    void logout(clearSession, () => router.push("/"));
  };

  const handleLogoutAll = () => {
    if (!window.confirm("Log out of all devices? This revokes every refresh session.")) return;
    void logoutAllDevices(clearSession, () => router.push("/"));
  };

  const firstName = user?.fullName?.split(" ")[0] ?? "Traveler";
  const initials =
    user?.fullName
      ?.split(" ")
      .map((n) => n[0])
      .slice(0, 2)
      .join("")
      .toUpperCase() ?? "?";

  const businessName = user?.partner?.businessName ?? "Your Business";
  const businessInitials = businessName
    .split(" ")
    .map((w: string) => w[0])
    .slice(0, 2)
    .join("")
    .toUpperCase();

  const mobileNav = isPartnerOnboarding
    ? [{ href: "/partner", label: "Setup", icon: Package }]
    : isPartnerMode
      ? partnerMobileNav
      : [primaryNav[0], primaryNav[1], primaryNav[2], libraryNav[0], accountNav[1]];

  /** Any partner (onboarded or not) uses the partner-styled chrome. */
  const usePartnerChrome = isPartner;

  return (
    <div className="min-h-screen bg-[#0A0E1A]">
      {/* ── Desktop Sidebar ────────────────────────────── */}
      <aside className="fixed inset-y-4 left-4 z-40 hidden w-[228px] flex-col rounded-2xl border border-white/8 bg-[#111827]/80 p-4 shadow-[0_8px_40px_rgba(0,0,0,0.5)] backdrop-blur-2xl lg:flex">
        {/* Logo */}
        <Link
          href={isPartnerMode ? "/partner/dashboard" : isPartnerOnboarding ? "/partner" : "/dashboard"}
          className="mb-6 flex items-center gap-2.5 px-2 font-display text-lg font-bold text-white"
        >
          <motion.span
            className="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-[#D4A853] to-[#E8614D]"
            whileHover={{ scale: 1.08, rotate: 5 }}
          >
            <Compass className="h-4 w-4 text-white" strokeWidth={2} />
          </motion.span>
          <span>
            Explore<span className="text-[#D4A853]">NEXT</span>
          </span>
        </Link>

        {/* Identity strip — switches between user and business */}
        {usePartnerChrome ? (
          <div className="mb-5 rounded-xl border border-[#D4A853]/12 bg-[#D4A853]/5 px-3 py-3">
            <div className="flex items-center gap-3">
              <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-gradient-to-br from-[#D4A853]/40 to-[#D4A853]/15 font-mono-data text-xs font-bold text-[#D4A853]">
                {businessInitials}
              </div>
              <div className="min-w-0">
                <p className="truncate text-xs font-bold text-white">{businessName}</p>
                <span className="role-badge role-badge-partner text-[9px]">
                  {isPartnerMode ? "Partner Hub" : "Setup pending"}
                </span>
              </div>
            </div>
          </div>
        ) : (
          <div className="mb-4 flex items-center gap-3 rounded-xl border border-white/8 bg-white/5 px-3 py-2.5">
            <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-gradient-to-br from-[#D4A853]/30 to-[#E8614D]/20 font-mono-data text-xs font-bold text-[#D4A853]">
              {initials}
            </div>
            <div className="min-w-0 flex-1">
              <p className="truncate text-xs font-semibold text-white">{firstName}</p>
              <div className="flex items-center gap-1">
                {isPro ? (
                  <span className="gold-badge">Pro ✦</span>
                ) : (
                  <span className="text-[10px] text-white/30">Free plan</span>
                )}
              </div>
            </div>
          </div>
        )}

        {/* ── Partner onboarding (pre-approval): hide the entire Hub nav ── */}
        {isPartnerOnboarding ? (
          <nav className="flex flex-1 flex-col gap-1 overflow-y-auto">
            <div className="rounded-xl border border-[#D4A853]/20 bg-[#D4A853]/5 p-4">
              <p className="text-sm font-semibold text-white">Complete your partner setup</p>
              <p className="mt-1 text-xs text-white/50">
                Finish business onboarding to unlock your dashboard, listings, and bookings.
              </p>
              <Link
                href="/partner"
                className="mt-3 flex items-center justify-center gap-2 rounded-lg bg-gradient-to-r from-[#D4A853] to-[#E8614D] px-3 py-2 text-xs font-semibold text-white"
              >
                <Plus className="h-4 w-4" />
                Start onboarding
              </Link>
            </div>
          </nav>
        ) : isPartnerMode ? (
          /* ── Partner Hub Nav (onboarded) ── */
          <nav className="flex flex-1 flex-col gap-1 overflow-y-auto">
            {partnerNav.map((section) => (
              <div key={section.label}>
                <p className="mb-1 mt-4 px-3 text-[9px] font-bold uppercase tracking-[0.18em] text-white/25 first:mt-0">
                  {section.label}
                </p>
                {section.items.map((item) => (
                  <NavLink
                    key={item.href}
                    item={{ ...item, match: (pp) => pp === item.href || pp.startsWith(`${item.href}/`) }}
                    pathname={p}
                    layoutId="partner-nav-active"
                  />
                ))}
              </div>
            ))}

            <div className="mt-3">
              <NotificationsLink />
            </div>

            {/* Add new listing CTA */}
            <div className="mt-4">
              <Link
                href="/partner/inventory"
                className="flex items-center gap-2 rounded-xl border border-dashed border-[#D4A853]/25 px-3 py-2.5 text-sm font-medium text-[#D4A853]/60 transition hover:border-[#D4A853]/50 hover:text-[#D4A853]"
              >
                <Plus className="h-4 w-4" />
                Add New Listing
              </Link>
            </div>

            {/* Suggest a Place — only for pro users */}
            {isPro && (
              <div className="mt-4 border-t border-white/8 pt-3">
                <Link
                  href="/places/submit"
                  className={cn(
                    "flex items-center gap-3 rounded-xl px-3 py-2 text-xs font-medium transition-colors",
                    p.startsWith("/places/submit")
                      ? "text-[#D4A853]"
                      : "text-white/30 hover:text-white/60"
                  )}
                >
                  <MapPinned className="h-3.5 w-3.5 shrink-0" strokeWidth={1.75} />
                  Suggest a Place
                </Link>
              </div>
            )}
          </nav>
        ) : (
          /* ── Traveler Nav ── */
          <nav className="flex flex-1 flex-col overflow-y-auto">
            {primaryNav.map((item) => {
              const isPlanner = item.href === "/planner";
              if (isPlanner && !isPro) {
                return (
                  <button
                    key={item.href}
                    type="button"
                    onClick={() => setShowPlannerUpgrade(true)}
                    className="relative flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-left text-sm font-medium text-white/35 transition-colors hover:text-white/55"
                  >
                    <item.icon className="h-[17px] w-[17px] shrink-0" strokeWidth={1.75} />
                    <span className="flex-1">{item.label}</span>
                    <Lock className="h-3.5 w-3.5 text-accent/80" />
                  </button>
                );
              }
              return <NavLink key={item.href} item={item} pathname={p} />;
            })}

            <NavSection label="Your Library" />
            {libraryItems.map((item) => (
              <NavLink key={item.href} item={item} pathname={p} />
            ))}

            {isPro && (
              <>
                <NavSection label="Pro Perks ✦" />
                {proNav.map((item) => (
                  <NavLink key={item.href + "-pro"} item={item} pathname={p} pro />
                ))}
              </>
            )}

            <NavSection label="Account" />
            <NotificationsLink />
            {isPro ? (
              <NavLink
                item={{
                  href: "/profile/settings",
                  label: "Settings",
                  icon: Settings,
                  match: (pp) => pp.startsWith("/profile/settings"),
                }}
                pathname={p}
              />
            ) : (
              accountNav.map((item) => (
                <NavLink key={item.href} item={item} pathname={p} />
              ))
            )}

            {isAdmin && (
              <>
                <NavSection label="Platform" />
                <Link
                  href="/admin/analytics"
                  className={cn(
                    "flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors",
                    p.startsWith("/admin")
                      ? "text-red-400"
                      : "text-white/40 hover:text-red-400"
                  )}
                >
                  <Shield className="h-[17px] w-[17px]" strokeWidth={1.75} />
                  Admin Console
                </Link>
              </>
            )}

          </nav>
        )}

        {/* Logout */}
        <button
          type="button"
          onClick={handleLogout}
          className="mt-3 flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium text-white/30 transition-colors hover:bg-red-500/10 hover:text-red-400"
        >
          <LogOut className="h-[17px] w-[17px]" strokeWidth={1.75} />
          Log out
        </button>
        <button
          type="button"
          onClick={handleLogoutAll}
          className="flex w-full items-center gap-3 rounded-xl px-3 py-2 text-xs font-medium text-white/20 transition-colors hover:bg-red-500/10 hover:text-red-400"
        >
          Log out all devices
        </button>
      </aside>

      {/* ── Mobile Bottom Nav ──────────────────────────── */}
      <nav className="fixed bottom-4 left-4 right-4 z-40 flex justify-around rounded-2xl border border-white/8 bg-[#111827]/90 px-2 py-2 backdrop-blur-2xl lg:hidden">
        {mobileNav.map((item) => {
          const isPlanner = item.href === "/planner";
          const active =
            "match" in item
              ? (item as { match: (p: string) => boolean }).match(p)
              : p === item.href || p.startsWith(`${item.href}/`);
          if (isPlanner && !isPro) {
            return (
              <button
                key={item.href}
                type="button"
                onClick={() => setShowPlannerUpgrade(true)}
                className="flex flex-col items-center gap-0.5 rounded-xl px-3 py-1.5 text-[10px] font-medium text-white/30"
              >
                <item.icon className="h-5 w-5" strokeWidth={1.75} />
                {item.label}
              </button>
            );
          }
          return (
            <Link
              key={item.href}
              href={item.href}
              className={cn(
                "flex flex-col items-center gap-0.5 rounded-xl px-3 py-1.5 text-[10px] font-medium transition-colors",
                active ? "text-[#D4A853]" : "text-white/35"
              )}
            >
              <item.icon className="h-5 w-5" strokeWidth={1.75} />
              {item.label}
            </Link>
          );
        })}
      </nav>

      {/* ── Main content ───────────────────────────────── */}
      <main className="relative z-[1] min-h-screen pb-24 pt-4 lg:ml-[260px] lg:pb-8 lg:pr-6 lg:pt-6">
        <div className="mx-auto max-w-7xl px-4 lg:px-0">{children}</div>
      </main>
      <PremiumUpgradeModal open={showPlannerUpgrade} onClose={() => setShowPlannerUpgrade(false)} />
    </div>
  );
}
