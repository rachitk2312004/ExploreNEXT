"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useAuthStore } from "@/store/auth-store";
import { logout } from "@/lib/auth-logout";
import { Button } from "@/components/ui/button";
import { Compass } from "lucide-react";
import { cn } from "@/lib/utils";

const links = [
  { href: "/#features", label: "Features" },
  { href: "/explore", label: "Discover" },
  { href: "/feed", label: "Community" },
  { href: "/#pricing", label: "Pricing" },
];

export function Navbar({ variant = "light" }: { variant?: "light" | "hero" }) {
  const router = useRouter();
  const { isAuthenticated, clearSession } = useAuthStore();
  const onHero = variant === "hero";

  const handleLogout = () => {
    void logout(clearSession, () => router.push("/"));
  };

  return (
    <header
      className={cn(
        "fixed inset-x-0 top-0 z-50 transition-all duration-300",
        onHero
          ? "border-b border-white/8 bg-[#0A0E1A]/60 backdrop-blur-xl"
          : "border-b border-white/8 bg-[#0A0E1A]/90 backdrop-blur-xl"
      )}
    >
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
        {/* Logo */}
        <Link
          href="/"
          className="flex items-center gap-2.5 font-display text-xl font-semibold tracking-tight text-white"
        >
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-[#D4A853] to-[#E8614D]">
            <Compass className="h-4.5 w-4.5 text-white" strokeWidth={2} />
          </div>
          <span>
            Explore<span className="text-[#D4A853]">NEXT</span>
          </span>
        </Link>

        {/* Nav links */}
        <nav className="hidden items-center gap-8 md:flex">
          {links.map((l) => (
            <Link
              key={l.href}
              href={l.href}
              className="text-sm font-medium text-white/70 transition-colors hover:text-white"
            >
              {l.label}
            </Link>
          ))}
        </nav>

        {/* Auth actions */}
        <div className="flex items-center gap-2 sm:gap-3">
          {isAuthenticated ? (
            <>
              <Link
                href="/dashboard"
                className="hidden text-sm font-medium text-white/80 transition-colors hover:text-white sm:block"
              >
                Dashboard
              </Link>
              <Button
                variant="outline"
                size="sm"
                className="border-white/15 bg-white/8 text-white hover:bg-white/15"
                onClick={handleLogout}
              >
                Log out
              </Button>
            </>
          ) : (
            <>
              <Link href="/login">
                <Button
                  variant="ghost"
                  size="sm"
                  className="text-white/80 hover:bg-white/10 hover:text-white"
                >
                  Log in
                </Button>
              </Link>
              <Link href="/register">
                <Button
                  size="sm"
                  className="bg-gradient-to-r from-[#D4A853] to-[#c19635] text-[#0A0E1A] shadow-lg shadow-[#D4A853]/25 hover:from-[#e0b85e] hover:to-[#D4A853]"
                >
                  Get started
                </Button>
              </Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
}
