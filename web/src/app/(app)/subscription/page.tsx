"use client";

import { useState } from "react";
import { upgradeSubscription } from "@/lib/api/users";
import { useAuthStore } from "@/store/auth-store";
import { FeatureComparison } from "@/components/subscription/feature-comparison";
import { StickyUpgradeBar } from "@/components/subscription/sticky-upgrade-bar";
import { toast } from "sonner";

export default function SubscriptionPage() {
  const user = useAuthStore((s) => s.user);
  const setUser = useAuthStore((s) => s.setUser);
  const [loading, setLoading] = useState(false);
  const isPremium = user?.subscriptionType === "PREMIUM";

  const upgrade = async () => {
    setLoading(true);
    try {
      const res = await upgradeSubscription();
      if (res.data) {
        setUser(res.data);
        toast.success("Welcome to Premium!");
      }
    } catch {
      toast.error("Upgrade failed");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="pb-28">
      <p className="font-mono-data text-xs uppercase tracking-widest text-text-secondary">Plans</p>
      <h1 className="mt-1 font-display text-3xl font-semibold text-primary">Choose your journey</h1>
      <p className="mt-2 max-w-xl text-text-secondary">
        Magazine-clear comparison—no fine print. Upgrade when you&apos;re ready for the full AI travel stack.
      </p>

      <div className="mt-10">
        <FeatureComparison />
      </div>

      <section className="mt-12 rounded-[14px] border border-border bg-surface p-6">
        <div className="flex items-center gap-4">
          <div className="flex h-12 w-12 items-center justify-center rounded-full bg-accent/20 font-display text-lg font-semibold text-accent">
            R
          </div>
          <div>
            <p className="font-display text-lg italic text-primary">
              &ldquo;Saved ₹4,200 on my Manali trip&rdquo;
            </p>
            <p className="mt-1 text-sm text-text-secondary">Riya K. · Premium member</p>
          </div>
        </div>
      </section>

      {isPremium && (
        <p className="mt-8 text-center text-sm text-success">
          You&apos;re on Premium — all features unlocked.
        </p>
      )}

      <StickyUpgradeBar onUpgrade={upgrade} loading={loading} hidden={isPremium} />
    </div>
  );
}
