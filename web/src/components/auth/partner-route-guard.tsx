"use client";

import { useEffect } from "react";
import { usePathname, useRouter } from "next/navigation";
import { useAuthStore } from "@/store/auth-store";
import { getPartnerTravelerRedirect } from "@/lib/auth-routing";

/** Keeps partners off traveler routes (dashboard, profile complete, explore, etc.). */
export function PartnerRouteGuard({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const { user, isHydrated } = useAuthStore();

  useEffect(() => {
    if (!isHydrated || !user || !pathname) return;
    const target = getPartnerTravelerRedirect(pathname, user);
    if (target) router.replace(target);
  }, [isHydrated, user, pathname, router]);

  return <>{children}</>;
}
