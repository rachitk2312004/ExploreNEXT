"use client";

import { usePathname } from "next/navigation";
import { useAuthStore } from "@/store/auth-store";
import { isPremiumUser } from "@/lib/premium";
import { PremiumUpgradeModal } from "@/components/subscription/premium-upgrade-modal";
import { useState } from "react";

export default function PlannerLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const user = useAuthStore((s) => s.user);
  const premium = isPremiumUser(user);
  const [showUpgrade, setShowUpgrade] = useState(!premium);

  if (pathname?.startsWith("/planner/shared/")) {
    return <>{children}</>;
  }

  if (premium) {
    return <>{children}</>;
  }

  return (
    <>
      <div className="mx-auto max-w-lg px-4 py-20 text-center">
        <p className="font-display text-2xl font-semibold text-primary">Smart trip planner is Premium</p>
        <p className="mt-2 text-sm text-text-secondary">
          Upgrade for natural-language planning with AI-assisted intent, day-by-day itineraries, and
          inventory-ranked recommendations.
        </p>
        <button
          type="button"
          className="mt-6 text-sm font-medium text-accent hover:underline"
          onClick={() => setShowUpgrade(true)}
        >
          See Premium benefits
        </button>
      </div>
      <PremiumUpgradeModal open={showUpgrade} onClose={() => setShowUpgrade(false)} />
    </>
  );
}
