"use client";

import { useEffect } from "react";
import { usePathname, useRouter } from "next/navigation";
import { useAuthStore } from "@/store/auth-store";

export function PartnerRoleGuard({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const { user, isHydrated, hasRole } = useAuthStore();
  const p = pathname ?? "";

  /** The setup landing page is always reachable; everything else in the Hub requires onboarding. */
  const isSetupLanding = p === "/partner";
  const hasOnboarded = Boolean(user?.bookingPartnerId);
  const isAdmin = hasRole("ADMIN");

  useEffect(() => {
    if (!isHydrated) return;
    if (!user) {
      const redirect = encodeURIComponent(pathname ?? "/partner/dashboard");
      router.replace(`/login?redirect=${redirect}`);
      return;
    }
    if (!hasRole("PARTNER") && !isAdmin) {
      router.replace("/partner/onboard");
      return;
    }
    // Partner who has not completed onboarding may only see the setup landing page.
    if (hasRole("PARTNER") && !isAdmin && !hasOnboarded && !isSetupLanding) {
      router.replace("/partner");
    }
  }, [isHydrated, user, hasRole, isAdmin, hasOnboarded, isSetupLanding, router, pathname]);

  if (!isHydrated || !user || (!hasRole("PARTNER") && !isAdmin)) {
    return <p className="text-text-secondary">Checking partner access…</p>;
  }

  if (hasRole("PARTNER") && !isAdmin && !hasOnboarded && !isSetupLanding) {
    return <p className="text-text-secondary">Redirecting to partner setup…</p>;
  }

  return <>{children}</>;
}
