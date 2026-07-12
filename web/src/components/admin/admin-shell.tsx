"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useState } from "react";
import { motion } from "framer-motion";
import { useAuthStore } from "@/store/auth-store";
import { logout } from "@/lib/auth-logout";
import {
  LayoutDashboard,
  Users,
  MapPin,
  Star,
  Store,
  Flag,
  MessageSquare,
  Menu,
  X,
  Compass,
  ShieldAlert,
  LogOut,
  Tag,
  Hotel,
  BedDouble,
  Home,
  Car,
  Bus,
  Bike,
  Wallet,
  Sparkles,
} from "lucide-react";
import { cn } from "@/lib/utils";

const NAV_SECTIONS = [
  {
    label: "Control Center",
    items: [
      { href: "/admin/analytics", label: "Overview", icon: LayoutDashboard },
      { href: "/admin/finance", label: "Finance", icon: Wallet },
      { href: "/admin/ai", label: "AI Planner", icon: Sparkles },
    ],
  },
  {
    label: "Platform",
    items: [
      { href: "/admin/users", label: "Users", icon: Users },
      { href: "/admin/partners", label: "Partners", icon: Store },
      { href: "/admin/hotels", label: "Hotels", icon: Hotel },
      { href: "/admin/hostels", label: "Hostels", icon: BedDouble },
      { href: "/admin/houses", label: "Homestays", icon: Home },
      { href: "/admin/taxis", label: "Taxis", icon: Car },
      { href: "/admin/buses", label: "Buses", icon: Bus },
      { href: "/admin/bikes", label: "Bikes", icon: Bike },
      { href: "/admin/cars", label: "Cars", icon: Car },
      { href: "/admin/places", label: "Listings", icon: MapPin },
      { href: "/admin/categories", label: "Categories", icon: Tag },
    ],
  },
  {
    label: "Content & Finance",
    items: [
      { href: "/admin/reviews", label: "Reviews", icon: Star },
      { href: "/admin/content", label: "Social Content", icon: Flag },
      { href: "/admin/messages", label: "Messages", icon: MessageSquare },
    ],
  },
  {
    label: "Operations",
    items: [
      { href: "/admin/moderation", label: "Moderation", icon: ShieldAlert },
    ],
  },
];

export function AdminShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const { clearSession } = useAuthStore();
  const [open, setOpen] = useState(false);

  const handleLogout = () => {
    void logout(clearSession, () => router.push("/"));
  };

  const SidebarContent = () => (
    <div className="flex h-full flex-col">
      {/* Logo */}
      <div className="mb-6 flex items-center gap-2.5 px-2">
        <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-[#D4A853] to-[#E8614D]">
          <Compass className="h-4 w-4 text-white" strokeWidth={2} />
        </div>
        <div>
          <span className="font-display text-lg font-bold text-white">
            Explore<span className="text-[#D4A853]">NEXT</span>
          </span>
          <p className="text-[9px] font-bold uppercase tracking-[0.15em] text-red-400/80">
            Admin Console
          </p>
        </div>
      </div>

      {/* Role badge */}
      <div className="mb-5 flex items-center gap-2 rounded-xl border border-red-500/15 bg-red-500/8 px-3 py-2.5">
        <ShieldAlert className="h-4 w-4 text-red-400" />
        <span className="text-xs font-semibold text-red-300">Platform Administrator</span>
      </div>

      {/* Nav */}
      <nav className="flex flex-1 flex-col overflow-y-auto">
        {NAV_SECTIONS.map((section) => (
          <div key={section.label}>
            <p className="mb-1 mt-5 px-3 text-[9px] font-bold uppercase tracking-[0.18em] text-white/25 first:mt-0">
              {section.label}
            </p>
            {section.items.map(({ href, label, icon: Icon }) => {
              const active = pathname === href || pathname?.startsWith(`${href}/`);
              return (
                <Link
                  key={href}
                  href={href}
                  onClick={() => setOpen(false)}
                  className="relative"
                >
                  {active && (
                    <motion.span
                      layoutId="admin-nav-active"
                      className="absolute inset-0 rounded-xl bg-red-500/12"
                      transition={{ type: "spring", stiffness: 380, damping: 30 }}
                    />
                  )}
                  <span
                    className={cn(
                      "relative flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors",
                      active ? "text-red-300" : "text-white/40 hover:text-white"
                    )}
                  >
                    <Icon className="h-[17px] w-[17px] shrink-0" strokeWidth={1.75} />
                    {label}
                  </span>
                </Link>
              );
            })}
          </div>
        ))}
      </nav>

      {/* Back to app */}
      <div className="mt-4 border-t border-white/8 pt-4">
        <Link
          href="/dashboard"
          className="mb-2 flex items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-white/30 transition hover:text-white"
        >
          ← Back to traveler app
        </Link>
        <button
          type="button"
          onClick={handleLogout}
          className="flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium text-white/25 transition hover:bg-red-500/10 hover:text-red-400"
        >
          <LogOut className="h-[17px] w-[17px]" strokeWidth={1.75} />
          Log out
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-[#0A0E1A]">
      {/* Mobile menu toggle */}
      <button
        type="button"
        className="fixed left-4 top-4 z-50 rounded-xl border border-white/8 bg-[#111827]/90 p-2.5 backdrop-blur-md lg:hidden"
        onClick={() => setOpen(!open)}
        aria-label="Toggle menu"
      >
        {open ? (
          <X className="h-5 w-5 text-white" />
        ) : (
          <Menu className="h-5 w-5 text-white" />
        )}
      </button>

      {/* Desktop sidebar */}
      <aside className="fixed inset-y-4 left-4 z-40 hidden w-[232px] rounded-2xl border border-white/8 bg-[#111827]/85 p-4 shadow-[0_8px_40px_rgba(0,0,0,0.5)] backdrop-blur-2xl lg:flex lg:flex-col">
        <SidebarContent />
      </aside>

      {/* Mobile overlay */}
      {open && (
        <button
          type="button"
          className="fixed inset-0 z-30 bg-[#0A0E1A]/70 backdrop-blur-sm lg:hidden"
          onClick={() => setOpen(false)}
          aria-label="Close menu"
        />
      )}

      {/* Mobile drawer */}
      <aside
        className={cn(
          "fixed inset-y-0 left-0 z-40 flex w-72 flex-col border-r border-white/8 bg-[#111827] p-4 transition-transform lg:hidden",
          open ? "translate-x-0" : "-translate-x-full"
        )}
      >
        <SidebarContent />
      </aside>

      <main className="min-h-screen p-4 pt-16 lg:ml-[264px] lg:p-8 lg:pt-8">
        {children}
      </main>
    </div>
  );
}
