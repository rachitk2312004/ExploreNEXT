"use client";

import { useEffect } from "react";
import { usePathname, useRouter } from "next/navigation";
import { useAuthStore } from "@/store/auth-store";

export function PartnerRoleGuard({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const { user, isHydrated, hasRole } = useAuthStore();

  useEffect(() => {
    if (!isHydrated) return;
    if (!user) {
      const redirect = encodeURIComponent(pathname ?? "/partner/dashboard");
      router.replace(`/login?redirect=${redirect}`);
      return;
    }
    if (!hasRole("PARTNER") && !hasRole("ADMIN")) {
      router.replace("/partner/onboard");
    }
  }, [isHydrated, user, hasRole, router, pathname]);

  if (!isHydrated || !user || (!hasRole("PARTNER") && !hasRole("ADMIN"))) {
    return <p className="text-text-secondary">Checking partner access…</p>;
  }

  return <>{children}</>;
}
